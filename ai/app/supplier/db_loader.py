"""
db_loader.py
------------
Loads supplier + order data from the PostgreSQL database that mirrors the
structure returned by generate_synthetic_data():

    suppliers : DataFrame  columns → SupplierID, SupplierName
    orders    : DataFrame  columns → SupplierID, ProductID, OrderDate,
                                      ReceiptDate, UnitsOrdered, UnitsReceived,
                                      DefectiveUnits, DeliveredOnTime, UnitPrice

If the database doesn't have enough data (< MIN_SUPPLIERS suppliers with
MIN_ORDERS_PER_SUPPLIER orders each), falls back to the synthetic generator
but with REAL supplier names injected when they're available.
"""

import os
import warnings
from typing import Tuple

import pandas as pd
import numpy as np

warnings.filterwarnings("ignore")

# ── tunables ──────────────────────────────────────────────────────────────────
MIN_SUPPLIERS          = 3   # minimum real suppliers needed to skip synthetic fallback
MIN_ORDERS_PER_SUPPLIER = 3  # minimum orders per supplier for meaningful features

# ── DB connection (reads from env vars, mirrors application.yml defaults) ─────
DB_CONFIG = {
    "host":     os.getenv("DB_HOST",     "localhost"),
    "port":     int(os.getenv("DB_PORT", "5432")),
    "dbname":   os.getenv("DB_NAME",     "pharmacy"),
    "user":     os.getenv("DB_USER",     "postgres"),
    "password": os.getenv("DB_PASSWORD", "Mo17112003"),
}


def _get_connection():
    """Return a psycopg2 connection, or raise ImportError with a helpful hint."""
    try:
        import psycopg2
        return psycopg2.connect(**DB_CONFIG)
    except ImportError:
        raise ImportError("psycopg2 not installed. Run: pip install psycopg2-binary")
    except Exception as exc:
        raise ConnectionError(f"Cannot connect to PostgreSQL: {exc}") from exc


def _load_real_suppliers(conn) -> pd.DataFrame:
    """Load the supplier master list from the Supplier table.

    Returns an empty DataFrame (not an exception) when the table is missing
    or the read fails, so callers can fall back to synthetic data cleanly.
    """
    query = """
        SELECT
            supplier_id::text          AS "SupplierID",
            COALESCE(supplier_name, 'Supplier_' || supplier_id::text) AS "SupplierName"
        FROM supplier
        WHERE UPPER(active_status::text) = 'ACTIVE'
        ORDER BY supplier_id
    """
    try:
        return pd.read_sql(query, conn)
    except Exception as exc:
        conn.rollback()
        print(f"  ⚠ Could not read supplier table ({exc.__class__.__name__}: {exc}). "
              "Proceeding without real supplier list.")
        return pd.DataFrame(columns=["SupplierID", "SupplierName"])


def _load_order_log(conn) -> pd.DataFrame:
    """
    Load per-PO performance records from ai_supplier_order_log
    and join with Supplier to get names.

    Returns DataFrame with model-expected column names.
    """
    query = """
        SELECT
            aol.supplier_id::text                                      AS "SupplierID",
            COALESCE(s.supplier_name,
                     'Supplier_' || aol.supplier_id::text)             AS "SupplierName",
            COALESCE(aol.product_id::text, 'Product_Unknown')          AS "ProductID",
            aol.order_date                                             AS "OrderDate",
            COALESCE(
                aol.actual_delivery_date,
                aol.order_date + INTERVAL '7 days'
            )                                                          AS "ReceiptDate",
            GREATEST(aol.units_ordered,  1)                            AS "UnitsOrdered",
            GREATEST(aol.units_received, 0)                            AS "UnitsReceived",
            GREATEST(aol.defective_units, 0)                           AS "DefectiveUnits",
            CASE
                WHEN aol.actual_delivery_date IS NOT NULL
                     AND aol.expected_date IS NOT NULL
                     AND aol.actual_delivery_date <= aol.expected_date  THEN 1
                WHEN aol.actual_delivery_date IS NOT NULL
                     AND aol.expected_date IS NULL                      THEN 1
                ELSE 0
            END                                                        AS "DeliveredOnTime",
            GREATEST(aol.unit_price, 0.01)                             AS "UnitPrice"
        FROM public.ai_supplier_order_log aol
        JOIN public.supplier s ON s.supplier_id = aol.supplier_id
        ORDER BY aol.supplier_id, aol.order_date
    """
    try:
        df = pd.read_sql(query, conn)
    except Exception as exc:
        conn.rollback()
        print(f"  ⚠ Could not read ai_supplier_order_log ({exc.__class__.__name__}: {exc}). "
              "Will use synthetic order data.")
        return pd.DataFrame()
    if not df.empty:
        df["OrderDate"]   = pd.to_datetime(df["OrderDate"])
        df["ReceiptDate"] = pd.to_datetime(df["ReceiptDate"])
    return df


def _has_enough_data(suppliers: pd.DataFrame, orders: pd.DataFrame) -> bool:
    """Return True when we have enough real data to skip synthetic fallback."""
    if suppliers.empty or orders.empty:
        return False
    per_supplier = orders.groupby("SupplierID").size()
    qualified    = (per_supplier >= MIN_ORDERS_PER_SUPPLIER).sum()
    return qualified >= MIN_SUPPLIERS


def _synthetic_with_real_names(real_suppliers: pd.DataFrame) -> Tuple[pd.DataFrame, pd.DataFrame]:
    """
    Run the existing synthetic generator, then replace supplier IDs/names with
    the real ones from the DB (as many as fit; extras stay synthetic).
    """
    from .data_loader import generate_synthetic_data
    synth_suppliers, synth_orders = generate_synthetic_data()

    if real_suppliers.empty:
        return synth_suppliers, synth_orders

    # Map synthetic IDs onto real ones (zip by position)
    id_map: dict = {}
    name_map: dict = {}
    for i, (_, row) in enumerate(real_suppliers.iterrows()):
        if i >= len(synth_suppliers):
            break
        old_id   = synth_suppliers.iloc[i]["SupplierID"]
        id_map[old_id]   = row["SupplierID"]
        name_map[old_id] = row["SupplierName"]

    # Apply the mapping
    synth_suppliers = synth_suppliers.copy()
    synth_orders    = synth_orders.copy()

    synth_suppliers["SupplierName"] = synth_suppliers.apply(
        lambda r: name_map.get(r["SupplierID"], r["SupplierName"]), axis=1
    )
    synth_suppliers["SupplierID"] = synth_suppliers["SupplierID"].map(
        lambda x: id_map.get(x, x)
    )
    synth_orders["SupplierID"] = synth_orders["SupplierID"].map(
        lambda x: id_map.get(x, x)
    )
    return synth_suppliers, synth_orders


# ── public API ────────────────────────────────────────────────────────────────

def count_real_orders() -> int:
    """Query the total row count in the SQL view ai_supplier_order_log.

    Returns 0 if the view does not exist or database is unavailable.
    """
    query = 'SELECT COUNT(*)::integer FROM public.ai_supplier_order_log'
    try:
        conn = _get_connection()
        try:
            with conn.cursor() as cursor:
                cursor.execute(query)
                row = cursor.fetchone()
                return int(row[0]) if row else 0
        finally:
            conn.close()
    except Exception as exc:
        print(f"  ⚠ Could not count real orders ({exc.__class__.__name__}: {exc}). Returning 0.")
        return 0


def load_supplier_data() -> Tuple[pd.DataFrame, pd.DataFrame, str]:
    """
    Primary entry point.

    Returns:
        suppliers   – DataFrame(SupplierID, SupplierName)
        orders      – DataFrame with model-expected columns
        data_source – 'database' | 'synthetic_with_real_names' | 'synthetic'
    """
    try:
        conn = _get_connection()
        try:
            real_suppliers = _load_real_suppliers(conn)
            orders         = _load_order_log(conn)
        finally:
            conn.close()

        if _has_enough_data(real_suppliers, orders):
            suppliers   = real_suppliers[["SupplierID", "SupplierName"]].drop_duplicates()
            data_source = "database"
            print(f"  → Loaded {len(suppliers)} suppliers and {len(orders)} order records from PostgreSQL.")
            return suppliers, orders, data_source

        # Not enough — synthetic with real names injected
        print(f"  → Insufficient DB data ({len(real_suppliers)} suppliers). "
              "Falling back to synthetic data with real supplier names.")
        suppliers, orders = _synthetic_with_real_names(real_suppliers)
        data_source = "synthetic_with_real_names" if not real_suppliers.empty else "synthetic"
        return suppliers, orders, data_source

    except (ImportError, ConnectionError) as exc:
        print(f"  ⚠ DB unavailable ({exc}). Using purely synthetic data.")
        from .data_loader import generate_synthetic_data
        suppliers, orders = generate_synthetic_data()
        return suppliers, orders, "synthetic"
