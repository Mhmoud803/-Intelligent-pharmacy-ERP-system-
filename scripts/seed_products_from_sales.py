#!/usr/bin/env python3
"""
seed_products_from_sales.py
===========================

Ingest the `pharmacy_forecast/data/sales.xlsx` transaction log into the
pharmacy ERP's `products` table — limited to the **top-N most frequently
occurring product codes** in the sales log (default N = 40, for testing).

What it does
------------
1.  (optional, with `--wipe`) TRUNCATEs the `products` table and every table
    that FKs to it, so the DB starts clean.
2.  Ensures a UNIQUE index on `products.sku` so repeat runs are idempotent.
3.  Reads `sales.xlsx` with pandas.
4.  **Counts how many times each `product_code` appears** in the transaction
    log (row-count frequency, not `sum(qty)`) and keeps only the top-N —
    default 40, configurable via `--top-n`. Ties are broken alphabetically
    on `product_code` for deterministic output.
5.  Aggregates that filtered subset *per `product_code`* and for each
    surviving product, UPSERTs a row into `products`:
        sku                  = product_code          (from dataset)
        name                 = item_id (most common) (from dataset, truncated)
        selling_price        = median(sell_price)    (from dataset)
        measurement_unit_id  = lookup / create based on `unit` (from dataset)
        cost, barcode,
        description,
        is_drug, controlled_substance,
        safety_stock_min,
        reorder_quantity,
        manufacturer,
        concentration        = deterministically mocked (seeded per-SKU)
        atc_id,
        preferred_supplier_id = NULL (nullable, no dataset source)
6.  Skips SKUs that already exist (ON CONFLICT DO NOTHING) unless `--update`
    is passed, in which case changed fields are overwritten.

Notes
-----
* The `products` schema does NOT have a dedicated `code` column; the closest
  match is `sku`. This script uses `sku` as the dataset's "product_code"
  anchor, which is what the rest of the app (AI forecast page, etc.) does.
* The path accepts both `.xlsx` and `.xls` — `sales.xlsx` is what ships in
  the repo; if you happen to have a real `.xls` file, install `xlrd>=2.0.0`
  and point `--file` at it.
* Connection uses the same env vars as Spring Boot's `application.yml`:
      SPRING_DATASOURCE_URL / _USERNAME / _PASSWORD
  with sensible defaults matching the dev database.

Usage
-----
  # idempotent — seed the top-40 most frequent product codes (default)
  python scripts/seed_products_from_sales.py

  # wipe first (deletes products + every dependent row), then re-seed
  python scripts/seed_products_from_sales.py --wipe

  # also update already-existing products where fields differ
  python scripts/seed_products_from_sales.py --update

  # pick a different top-N (e.g. 100 for integration tests)
  python scripts/seed_products_from_sales.py --top-n 100

  # seed ALL unique product codes — pre-refactor behaviour
  python scripts/seed_products_from_sales.py --top-n 0

  # dry run — parse + show a diff summary, write nothing
  python scripts/seed_products_from_sales.py --dry-run

Dependencies
------------
    pip install pandas openpyxl psycopg2-binary
    # (optional, only if you really have a .xls file:)
    pip install 'xlrd>=2.0.0'

The `pharmacy_forecast/.venv` created earlier already has pandas + openpyxl;
this script adds the `psycopg2-binary` need.
"""

from __future__ import annotations

import argparse
import hashlib
import logging
import os
import random
import sys
from pathlib import Path
from typing import Optional

import pandas as pd
import psycopg2
import psycopg2.extras

# ─────────────────────────────────────────────────────────────────────────────
# Configuration
# ─────────────────────────────────────────────────────────────────────────────

REPO_ROOT     = Path(__file__).resolve().parent.parent
DEFAULT_XLSX  = REPO_ROOT / "pharmacy_forecast" / "data" / "sales.xlsx"

# Match Spring Boot's application.yml defaults — override via env.
DEFAULT_DB_URL  = os.getenv(
    "SPRING_DATASOURCE_URL",
    "jdbc:postgresql://localhost:5432/pharmacy?preferQueryMode=simple",
)
DEFAULT_DB_USER = os.getenv("SPRING_DATASOURCE_USERNAME", "postgres")
DEFAULT_DB_PASS = os.getenv("SPRING_DATASOURCE_PASSWORD", "Mo17112003")

# Every table with a FK pointing at products(product_id). Order matters: we
# TRUNCATE them before the parent, even though CASCADE would work — this makes
# the wipe explicit and easy to audit.
DEPENDENT_TABLES = [
    "batches",
    "goods_receipt_line",
    "location_stock_level",
    "movement",
    "node_stock",
    "product_category",
    "products_ingredients",
    "reorder_level",
    "replenishment_request",
    "rfq_items",
    "sale_transaction_item",
    "stock_request",
    "transfer_item",
    '"Supplier_Product"',
    '"PO_items"',
]

# Optional ordered fallback list of Arabic pharma manufacturers — used to
# deterministically fill the mock `manufacturer` column.
MOCK_MANUFACTURERS = [
    "فاركو", "إيبيكو", "أميون", "سيجما", "ميدينا", "جلوبال نابى",
    "سيد", "الشرقية", "مصر للصناعات الدوائية", "هيبا فارما", "ماش فارما",
    "روش", "نوفارتس", "فايزر", "جلاكسو",
]


# ─────────────────────────────────────────────────────────────────────────────
# Connection helpers
# ─────────────────────────────────────────────────────────────────────────────

def parse_jdbc_url(jdbc: str) -> dict:
    """
    Translate a Spring-style JDBC URL into a psycopg2 kwargs dict.
    Example in: jdbc:postgresql://localhost:5432/pharmacy?preferQueryMode=simple
    Example out: {"host": "localhost", "port": 5432, "dbname": "pharmacy"}
    """
    if not jdbc.startswith("jdbc:postgresql://"):
        raise ValueError(f"Unsupported JDBC URL: {jdbc!r}")
    # Strip the leading "jdbc:" and URL-parse what's left.
    from urllib.parse import urlparse
    parsed = urlparse(jdbc[len("jdbc:"):])
    return {
        "host":   parsed.hostname or "localhost",
        "port":   parsed.port or 5432,
        "dbname": (parsed.path or "/pharmacy").lstrip("/"),
    }


def connect(args) -> psycopg2.extensions.connection:
    conn = psycopg2.connect(
        user=args.db_user,
        password=args.db_pass,
        **parse_jdbc_url(args.db_url),
    )
    conn.autocommit = False
    return conn


# ─────────────────────────────────────────────────────────────────────────────
# Excel ingestion
# ─────────────────────────────────────────────────────────────────────────────

def load_sales(path: Path) -> pd.DataFrame:
    """
    Read sales.xlsx / sales.xls → pandas DataFrame.

    Validates the columns we actually need and normalises their dtype.
    """
    if not path.exists():
        raise FileNotFoundError(
            f"Sales file not found: {path}\n"
            f"(expected `sales.xlsx` in pharmacy_forecast/data/)"
        )

    # pandas auto-picks openpyxl for .xlsx, xlrd for .xls.
    engine = "openpyxl" if path.suffix.lower() == ".xlsx" else "xlrd"
    df = pd.read_excel(path, engine=engine)

    required = {"product_code", "item_id"}
    missing = required - set(df.columns)
    if missing:
        raise ValueError(f"sales file is missing required columns: {missing}")

    # Coerce numeric columns that may have come in as strings.
    df["product_code"] = df["product_code"].astype(str).str.strip()
    df["item_id"]      = df["item_id"].astype(str).str.strip()
    if "sell_price" in df.columns:
        df["sell_price"] = pd.to_numeric(df["sell_price"], errors="coerce")
    if "unit" in df.columns:
        df["unit"] = df["unit"].astype(str).str.strip()

    # Remove obvious garbage placeholder rows.
    df = df[(df["product_code"] != "") & (df["product_code"] != "nan") & (df["product_code"] != ".")]
    df = df[(df["item_id"] != "") & (df["item_id"] != "nan") & (df["item_id"] != ".")]

    return df


def select_top_codes(df: pd.DataFrame, top_n: int) -> tuple[pd.DataFrame, pd.DataFrame]:
    """
    Rank every `product_code` by the number of transaction rows it owns, keep
    the top-N, and return (filtered_transactions_df, frequency_table_df).

    Frequency is ROW COUNT, i.e. "how many times the code appears in the log",
    not `sum(qty)` — that's what the spec asks for.

    * `top_n <= 0` → don't filter; return every code (keeps the old behaviour
      around as an escape hatch).
    * Ties on count are broken by `product_code` ascending for reproducibility.
    """
    counts = (
        df.groupby("product_code", sort=False)
          .size()
          .reset_index(name="appearance_count")
          .sort_values(["appearance_count", "product_code"], ascending=[False, True])
          .reset_index(drop=True)
    )

    if top_n and top_n > 0:
        counts = counts.head(top_n).copy()

    keep = set(counts["product_code"].tolist())
    filtered_df = df[df["product_code"].isin(keep)].copy()
    return filtered_df, counts


def aggregate_products(df: pd.DataFrame, freq_table: Optional[pd.DataFrame] = None) -> pd.DataFrame:
    """
    Collapse the per-invoice dataset into one row per product_code.

    Returns a DataFrame with these columns (NaN → None handled later):
        product_code, name, selling_price, unit, appearance_count

    If `freq_table` is given (output of `select_top_codes`), the rows are
    ordered by descending `appearance_count` so logs and `--dry-run` output
    reflect the ranking the caller asked for.
    """
    def _mode(series):
        m = series.mode(dropna=True)
        return m.iat[0] if not m.empty else None

    grouped = df.groupby("product_code", sort=False).agg(
        name          = ("item_id",    _mode),
        selling_price = ("sell_price", "median") if "sell_price" in df.columns else ("item_id", "count"),
        unit          = ("unit",       _mode)    if "unit"       in df.columns else ("item_id", "count"),
    ).reset_index()

    if freq_table is not None:
        grouped = grouped.merge(freq_table, on="product_code", how="left")
        grouped = grouped.sort_values(
            ["appearance_count", "product_code"], ascending=[False, True]
        ).reset_index(drop=True)
    else:
        grouped["appearance_count"] = None

    return grouped


# ─────────────────────────────────────────────────────────────────────────────
# Deterministic mock generator (stable across runs)
# ─────────────────────────────────────────────────────────────────────────────

class MockFiller:
    """Generates stable mock values from a seed derived from the SKU."""

    def __init__(self, seed_salt: str = "pharmacy-seed-v1"):
        self.salt = seed_salt

    def _rng(self, sku: str) -> random.Random:
        # Deterministic RNG per SKU so repeated runs produce identical mocks.
        h = hashlib.md5(f"{self.salt}:{sku}".encode()).hexdigest()
        return random.Random(int(h[:16], 16))

    def cost(self, sku: str, selling_price: Optional[int]) -> int:
        rng = self._rng(sku + ":cost")
        if selling_price is None or selling_price <= 0:
            return rng.randint(5, 80)
        margin = rng.uniform(0.55, 0.88)  # cost is 55%-88% of selling price
        return max(1, int(round(selling_price * margin)))

    def barcode(self, sku: str) -> str:
        rng = self._rng(sku + ":barcode")
        return "".join(str(rng.randint(0, 9)) for _ in range(13))

    def description(self, name: str) -> str:
        return f"منتج صيدلاني: {name}"[:500]

    def is_drug(self, sku: str) -> bool:
        return self._rng(sku + ":drug").random() > 0.25  # ~75% are drugs

    def controlled_substance(self, sku: str) -> bool:
        return self._rng(sku + ":controlled").random() < 0.05  # ~5%

    def safety_stock_min(self, sku: str) -> int:
        return self._rng(sku + ":safety").randint(5, 40)

    def reorder_quantity(self, sku: str) -> int:
        return self._rng(sku + ":reorder").randint(20, 200)

    def manufacturer(self, sku: str) -> str:
        rng = self._rng(sku + ":mfg")
        return rng.choice(MOCK_MANUFACTURERS)

    def concentration(self, sku: str) -> Optional[str]:
        rng = self._rng(sku + ":conc")
        if rng.random() < 0.35:
            return None  # not every product has a concentration
        n = rng.choice([5, 10, 20, 50, 100, 125, 200, 250, 400, 500, 1000])
        unit = rng.choice(["mg", "mg/5ml", "mg/ml", "%", "IU"])
        return f"{n}{unit}"


# ─────────────────────────────────────────────────────────────────────────────
# DB operations
# ─────────────────────────────────────────────────────────────────────────────

def ensure_sku_unique_index(cur) -> None:
    """
    The schema has a non-unique `idx_products_sku` index. We rely on
    ON CONFLICT(sku), which needs a UNIQUE constraint/index. Create one
    (partial, ignoring NULLs) if it doesn't already exist.
    """
    cur.execute("""
        CREATE UNIQUE INDEX IF NOT EXISTS ux_products_sku_notnull
        ON products (sku)
        WHERE sku IS NOT NULL;
    """)


def wipe_products(cur) -> None:
    """
    Truncate every table that references products, then the products table
    itself. RESTART IDENTITY so the auto-increment sequence is clean.
    """
    # Child tables first — explicit, safe, visible in logs.
    for tbl in DEPENDENT_TABLES:
        cur.execute(f'TRUNCATE TABLE {tbl} CASCADE;')
        logging.info("wiped %s", tbl)
    cur.execute("TRUNCATE TABLE products RESTART IDENTITY CASCADE;")
    logging.info("wiped products (identity reset)")


def resolve_unit_map(cur, units: list[str]) -> dict[str, int]:
    """
    Map every distinct `unit` string in the dataset to a `measurement_units.m_id`.
    Create new rows for units we've never seen (Arabic ones like "علبة", "شريط"…).
    """
    if not units:
        return {}

    cur.execute("SELECT m_id, name FROM measurement_units;")
    existing = {row[1].strip().lower(): row[0] for row in cur.fetchall()}

    # Map English defaults ↔ Arabic equivalents so we re-use the seeded units
    # instead of creating Arabic duplicates when possible.
    aliases = {
        "علبة":  "box",
        "box":   "box",
        "قارورة": "bottle",
        "زجاجة":  "bottle",
        "شريط":   "strip",
        "أنبوب":  "tube",
        "أمبول":  "vial",
        "أمبولة": "vial",
        "فيال":   "vial",
        "قطعة":   "piece",
        "وحدة":   "piece",
    }

    result: dict[str, int] = {}
    for raw in units:
        if not raw or raw.lower() == "nan":
            continue
        key = raw.strip()
        if not key:
            continue
        alias = aliases.get(key, key).lower()
        if alias in existing:
            result[key] = existing[alias]
            continue
        # Otherwise insert a new row and remember it.
        cur.execute(
            "INSERT INTO measurement_units (name, is_base_unit, con_fact, description, sympol) "
            "VALUES (%s, FALSE, 1, %s, %s) RETURNING m_id;",
            (key[:30], f"وحدة قياس: {key}"[:255], key[:255]),
        )
        m_id = cur.fetchone()[0]
        existing[alias] = m_id
        result[key] = m_id
        logging.info("created measurement_unit %r (m_id=%s)", key, m_id)

    return result


def upsert_products(cur, products_df: pd.DataFrame, unit_map: dict[str, int],
                    do_update: bool = False) -> tuple[int, int]:
    """
    INSERT each product row; ON CONFLICT(sku) either DO NOTHING (default) or
    DO UPDATE (when --update is passed).

    Returns (inserted, skipped_or_updated).
    """
    filler = MockFiller()
    inserted = 0
    updated_or_skipped = 0

    # Max column lengths from the live schema — truncate defensively.
    MAX_NAME            = 200   # VARCHAR(200)
    MAX_SKU             = 64
    MAX_BARCODE         = 130
    MAX_SCIENTIFIC_NAME = 100
    MAX_MANUFACTURER    = 255
    MAX_CONCENTRATION   = 50

    rows = []
    for _, r in products_df.iterrows():
        sku  = (r["product_code"] or "").strip()[:MAX_SKU]
        name = (r.get("name") or "").strip()[:MAX_NAME]
        if not sku or not name:
            continue

        selling_price = r.get("selling_price")
        if pd.isna(selling_price):
            selling_price = None
        else:
            selling_price = max(1, int(round(float(selling_price))))

        unit_val = r.get("unit")
        if pd.isna(unit_val):
            unit_val = None
        unit_id = unit_map.get(unit_val) if unit_val else None

        rows.append((
            name,                                                       # name
            filler.barcode(sku)[:MAX_BARCODE],                          # barcode
            sku,                                                        # sku
            None,                                                        # scientific_name
            filler.description(name),                                   # description
            filler.cost(sku, selling_price),                            # cost
            selling_price,                                              # selling_price
            filler.is_drug(sku),                                        # is_drug
            filler.controlled_substance(sku),                           # controlled_substance
            filler.safety_stock_min(sku),                               # safety_stock_min
            filler.reorder_quantity(sku),                               # reorder_quantity
            None,                                                        # preferred_supplier_id
            unit_id,                                                    # measurement_unit_id
            filler.manufacturer(sku)[:MAX_MANUFACTURER],                # manufacturer
            (filler.concentration(sku) or "")[:MAX_CONCENTRATION] or None,  # concentration
            None,                                                        # atc_id
        ))

    # Build a single batched statement. `execute_values` is fast and the
    # ON CONFLICT clause guarantees idempotency on `sku`.
    on_conflict = (
        """DO UPDATE SET
            name           = EXCLUDED.name,
            selling_price  = EXCLUDED.selling_price,
            cost           = EXCLUDED.cost,
            manufacturer   = EXCLUDED.manufacturer,
            concentration  = EXCLUDED.concentration,
            measurement_unit_id = EXCLUDED.measurement_unit_id
        """
        if do_update
        else "DO NOTHING"
    )

    sql = f"""
        INSERT INTO products (
            name, barcode, sku, scientific_name, description, cost,
            selling_price, is_drug, controlled_substance, safety_stock_min,
            reorder_quantity, preferred_supplier_id, measurement_unit_id,
            manufacturer, concentration, atc_id
        )
        VALUES %s
        ON CONFLICT (sku) WHERE sku IS NOT NULL {on_conflict}
        RETURNING (xmax = 0) AS inserted;
    """

    # chunk to keep statement size reasonable on very large datasets
    CHUNK = 500
    for i in range(0, len(rows), CHUNK):
        batch = rows[i : i + CHUNK]
        results = psycopg2.extras.execute_values(
            cur, sql, batch, template=None, page_size=CHUNK, fetch=True,
        )
        for (was_insert,) in results:
            if was_insert:
                inserted += 1
            else:
                updated_or_skipped += 1

    # Postgres' ON CONFLICT DO NOTHING suppresses RETURNING rows, so the
    # "skipped" count above is 0 on re-runs. Derive the true skipped count
    # from the known input size vs. actual insertions.
    total_considered = len(rows)
    skipped_or_updated = total_considered - inserted
    return inserted, skipped_or_updated


# ─────────────────────────────────────────────────────────────────────────────
# CLI
# ─────────────────────────────────────────────────────────────────────────────

def main() -> int:
    p = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    p.add_argument("--file",   type=Path, default=DEFAULT_XLSX,
                   help=f"Path to the sales file (default: {DEFAULT_XLSX})")
    p.add_argument("--wipe",   action="store_true",
                   help="TRUNCATE products + all dependent tables before seeding.")
    p.add_argument("--update", action="store_true",
                   help="On conflict(sku), update instead of skip.")
    p.add_argument("--dry-run", action="store_true",
                   help="Parse + summarise, but write nothing to the DB.")
    p.add_argument("--top-n", type=int, default=40,
                   help="Keep only the N most-frequent product codes "
                        "(default: 40). Pass 0 to seed every unique code.")
    p.add_argument("--db-url",  default=DEFAULT_DB_URL,  help="JDBC URL (Spring-style).")
    p.add_argument("--db-user", default=DEFAULT_DB_USER, help="DB user.")
    p.add_argument("--db-pass", default=DEFAULT_DB_PASS, help="DB password.")
    p.add_argument("--verbose", "-v", action="store_true", help="Verbose logging.")
    args = p.parse_args()

    logging.basicConfig(
        level=logging.DEBUG if args.verbose else logging.INFO,
        format="%(asctime)s %(levelname)-5s %(message)s",
        datefmt="%H:%M:%S",
    )

    # ── 1. Read + rank + aggregate the Excel ──────────────────────────────
    logging.info("reading %s …", args.file)
    df = load_sales(args.file)
    logging.info("%d rows, %d unique product_codes", len(df), df["product_code"].nunique())

    # Rank by appearance-count and (optionally) keep only the top N.
    df_top, freq_table = select_top_codes(df, args.top_n)
    if args.top_n and args.top_n > 0:
        kept = len(freq_table)
        logging.info(
            "filtered to top %d product_codes by frequency "
            "(%d transaction rows retained, range %d–%d appearances)",
            kept,
            len(df_top),
            int(freq_table["appearance_count"].min()),
            int(freq_table["appearance_count"].max()),
        )
    else:
        logging.info("--top-n 0 → seeding every unique product_code (no frequency filter)")

    products = aggregate_products(df_top, freq_table)
    logging.info("aggregated to %d unique products", len(products))

    if args.dry_run:
        preview_cols = ["product_code", "name", "appearance_count", "selling_price", "unit"]
        preview_cols = [c for c in preview_cols if c in products.columns]
        head_n = min(len(products), max(10, args.top_n or 10))
        logging.info("--dry-run set; here are the top %d products that WOULD be inserted:", head_n)
        print(products[preview_cols].head(head_n).to_string(index=False))
        return 0

    # ── 2. Connect ─────────────────────────────────────────────────────────
    conn = connect(args)
    try:
        with conn.cursor() as cur:
            ensure_sku_unique_index(cur)

            if args.wipe:
                logging.warning("--wipe set: DELETING all existing products + dependent rows!")
                wipe_products(cur)

            # ── 3. Resolve / create measurement_units ─────────────────────
            unit_vals = [u for u in products["unit"].dropna().unique().tolist() if u]
            unit_map  = resolve_unit_map(cur, unit_vals)
            logging.info("unit map contains %d entries", len(unit_map))

            # ── 4. Upsert ─────────────────────────────────────────────────
            inserted, other = upsert_products(cur, products, unit_map, do_update=args.update)
            action = "updated" if args.update else "skipped (existed)"
            logging.info("inserted %d products, %s %d", inserted, action, other)

            # ── 5. Final count ─────────────────────────────────────────────
            cur.execute("SELECT count(*) FROM products;")
            total = cur.fetchone()[0]
            logging.info("products table now has %d rows", total)

        conn.commit()
        logging.info("committed. done.")
        return 0

    except Exception:
        conn.rollback()
        logging.exception("seeding failed; rolled back")
        return 1
    finally:
        conn.close()


if __name__ == "__main__":
    sys.exit(main())
