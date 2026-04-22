#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
seed_mock_data_around_core_products.py
======================================

Senior DBE utility: wipe every operational table in the ERP, keep only the
core 40 products already in the `products` table (ingested from real sales
data), and rebuild a consistent, realistic mock dataset around THEM.

Hard rules (requirements from the spec, enforced in code)
---------------------------------------------------------
1.  Fetch the current top-40 products from `products`. Their primary keys
    (`product_id`) are captured once into `CORE_PRODUCT_IDS` and that is the
    ONLY product-id pool the seeder ever draws from for FK references.
2.  Safe deletion order: children first, parents last. No `TRUNCATE … CASCADE`
    shortcut — every table is DELETEd in the exact reverse of its FK-depth so
    the operation is transparent and can be rolled back on any error.
3.  Products outside the core-40 set are explicitly DELETEd after the wipe.
4.  Every FK column that ultimately points at `products.product_id` uses
    `random.choice(CORE_PRODUCT_IDS)`.
5.  Enum/check-constraint values, NOT NULL columns, UNIQUE constraints, and
    custom types (`generic_status_t`, `supplier_active_status_t`, the
    stock_type CHECK on `batches`) are respected. These were extracted from
    the live `information_schema` (not from the JPA entities — the DB is the
    source of truth).

What's preserved (never wiped)
------------------------------
    products (core 40 only)  |  supplier  |  categories  |  warehouse
    location                 |  users     |  roles       |  atc_codes
    measurement_units        |  ingredients (only if referenced)
    flyway_schema_history    (NEVER touched, ever)

What gets wiped + re-seeded
---------------------------
    Inventory:   batches, batches_shelves, shelves, location_stock_level,
                 node_stock, inventory_node, reorder_level, movement,
                 stock_request, replenishment_request, product_category,
                 products_ingredients, inventory_alert, stock_level_transaction,
                 product_audit_log, batch_transaction_log
    Warehouse:   warehouse_transfer + transfer_item, stock_transfer,
                 goods_receipt + goods_receipt_line, inspection_record
    Purchases:   purchase_order + "PO_items" (+ po_items, just cleared),
                 Supplier_Product, request_for_quotation + rfq_items,
                 rfq_quotation + rfq_quotation_item
    Sales:       sale_transaction + sale_transaction_item

Usage
-----
    # Preview everything (no DB writes)
    python scripts/seed_mock_data_around_core_products.py --dry-run

    # Execute (wipes + seeds in ONE transaction)
    python scripts/seed_mock_data_around_core_products.py

    # Change how much mock data gets generated
    python scripts/seed_mock_data_around_core_products.py \\
        --sales 120 --purchase-orders 30 --rfqs 10 --movements 60 \\
        --batches-per-product 4 --seed 7

    # Different DB
    python scripts/seed_mock_data_around_core_products.py \\
        --db-url jdbc:postgresql://localhost:5432/pharmacy

Dependencies
------------
    pip install psycopg2-binary
    # (already installed in pharmacy_forecast/.venv from earlier work)

Safety
------
    Wraps everything in a single transaction. If ANY step fails the whole
    thing rolls back and the DB is untouched. Exit code 0 on success, 1 on
    anything else.
"""

from __future__ import annotations

import argparse
import hashlib
import logging
import os
import random
import sys
from datetime import date, datetime, timedelta
from decimal import Decimal
from pathlib import Path
from typing import Any, Optional
from urllib.parse import urlparse

import psycopg2
import psycopg2.extras

# ─────────────────────────────────────────────────────────────────────────────
# Connection config — mirrors Spring Boot's application.yml defaults
# ─────────────────────────────────────────────────────────────────────────────

DEFAULT_DB_URL  = os.getenv(
    "SPRING_DATASOURCE_URL",
    "jdbc:postgresql://localhost:5432/pharmacy?preferQueryMode=simple",
)
DEFAULT_DB_USER = os.getenv("SPRING_DATASOURCE_USERNAME", "postgres")
DEFAULT_DB_PASS = os.getenv("SPRING_DATASOURCE_PASSWORD", "Mo17112003")


# ─────────────────────────────────────────────────────────────────────────────
# Deletion order. CHILDREN FIRST, parents last. Derived from the live FK graph:
#
#     information_schema.referential_constraints joined to
#     key_column_usage / constraint_column_usage.
#
# Nothing outside this list is touched by the wipe. Tables inside this list
# are DELETEd in order; if a table doesn't exist / is already empty, we skip.
# The core-40 products are preserved with a WHERE clause AFTER the wipe.
# ─────────────────────────────────────────────────────────────────────────────

DELETE_ORDER_CHILDREN_FIRST: list[str] = [
    # ---- leaves that have no one pointing at them ----
    "batches_shelves",          # → batches, shelves
    "batch_transaction_log",    # → batches (logical, no FK declared but logical child)
    "stock_level_transaction",  # standalone, but logically child of location_stock_level
    "product_audit_log",        # standalone log
    "inventory_alert",          # → products, batches (nullable)

    # ---- rfq fan-out ----
    "rfq_quotation_item",       # → rfq_quotation
    "rfq_quotation",            # → request_for_quotation
    "rfq_items",                # → request_for_quotation, products
    # request_for_quotation itself is wiped lower (after children)

    # ---- po + supplier links ----
    '"PO_items"',               # quoted, capitalised: FK -> purchase_order CASCADE
    "po_items",                 # lowercase twin with no FK, just clear it
    '"Supplier_Product"',       # → products CASCADE, supplier CASCADE

    # ---- receipts ----
    "inspection_record",        # → goods_receipt
    "goods_receipt_line",       # → goods_receipt, products
    "goods_receipt",            # → purchase_order, supplier, warehouse, users

    # ---- transfers ----
    "transfer_item",            # → warehouse_transfer, products
    "warehouse_transfer",       # → warehouse (both sides)
    "stock_transfer",           # → warehouse (both sides)
    "movement",                 # → products, warehouse

    # ---- sales ----
    "sale_transaction_item",    # → sale_transaction, products, batches
    "sale_transaction",         # → location, users

    # ---- stock-keeping surfaces ----
    "location_stock_level",     # → products, location
    "node_stock",               # → inventory_node, products
    "stock_request",            # → inventory_node, products
    "reorder_level",            # → products
    "replenishment_request",    # → products, location, supplier
    "product_category",         # → products, categories
    "products_ingredients",     # → products, ingredients
    "batches",                  # → products, location (self-ref via parent_batch_id)

    # ---- parent-side operational entities (after their leaves) ----
    "shelves",                  # → location
    "inventory_node",           # → warehouse

    # ---- purchases parents ----
    "purchase_order",           # → supplier, users, rfq
    "request_for_quotation",    # → users
]

# Tables we NEVER delete rows from.
# (flyway_schema_history is the schema-migration log — touching it is fatal.)
PRESERVED_TABLES: set[str] = {
    "products",          # core-40 preserved; extras pruned
    "supplier",
    "categories",
    "warehouse",
    "location",
    "users",
    "roles",
    "atc_codes",
    "measurement_units",
    "ingredients",
    "flyway_schema_history",
}


# ─────────────────────────────────────────────────────────────────────────────
# Fixed value pools (respect the DB CHECK constraints we already extracted)
# ─────────────────────────────────────────────────────────────────────────────

BATCH_STOCK_TYPES   = ["AVAILABLE", "SELLABLE", "QUARANTINE", "DAMAGED"]
MOVEMENT_TYPES      = ["TRANSFER", "RECEIPT", "ISSUE", "ADJUSTMENT"]  # no CHECK; free-form
GR_STATUSES         = ["PENDING", "BLOCKED", "RELEASED", "REJECTED"]
INSPECTION_STATUSES = ["PENDING", "PASSED", "FAILED"]
ST_STATUSES         = ["COMPLETED", "REFUNDED", "VOIDED"]
PAYMENT_METHODS     = ["CASH", "CREDIT_CARD", "DEBIT_CARD", "INSURANCE", "MOBILE_PAYMENT"]
SR_STATUSES         = ["PENDING", "FULFILLED", "REDIRECTED", "ESCALATED"]
WT_STATUSES         = ["PENDING", "IN_TRANSIT", "COMPLETED", "CANCELLED"]
GENERIC_STATUS_T    = ["DRAFT", "OPEN", "APPROVED", "REJECTED", "CLOSED", "CANCELLED"]
OPERATION_TYPES     = ["INCREMENT", "DECREMENT", "ADJUSTMENT", "TRANSFER"]
ALERT_TYPES         = ["LOW_STOCK", "NEAR_EXPIRY", "EXPIRED", "OVERSTOCK", "QUARANTINE"]


# ─────────────────────────────────────────────────────────────────────────────
# Helpers
# ─────────────────────────────────────────────────────────────────────────────

def parse_jdbc_url(jdbc: str) -> dict:
    """Translate a Spring-style JDBC URL into a psycopg2 kwargs dict."""
    if not jdbc.startswith("jdbc:postgresql://"):
        raise ValueError(f"Unsupported JDBC URL: {jdbc!r}")
    parsed = urlparse(jdbc[len("jdbc:"):])
    return {
        "host":   parsed.hostname or "localhost",
        "port":   parsed.port or 5432,
        "dbname": (parsed.path or "/pharmacy").lstrip("/"),
    }


def table_exists(cur, tbl: str) -> bool:
    """True if a table exists in the public schema (unquoted name)."""
    name = tbl.strip('"')
    cur.execute(
        "SELECT 1 FROM information_schema.tables "
        "WHERE table_schema='public' AND table_name=%s",
        (name,),
    )
    return cur.fetchone() is not None


def table_count(cur, tbl: str) -> int:
    cur.execute(f'SELECT COUNT(*) FROM {tbl}')
    return cur.fetchone()[0]


def pick_or_none(rng: random.Random, pool: list, p_none: float = 0.0):
    if not pool or (p_none and rng.random() < p_none):
        return None
    return rng.choice(pool)


# ─────────────────────────────────────────────────────────────────────────────
# Step 1: identify core 40
# ─────────────────────────────────────────────────────────────────────────────

def fetch_core_products(cur) -> list[dict]:
    """
    Grab every product currently in `products`. Per spec, this is the core set.
    If the table has != 40 rows, we warn but proceed — the rule is "use what's
    there" and the caller may have seeded a different N via --top-n previously.
    """
    cur.execute("""
        SELECT product_id, sku, name, COALESCE(selling_price, 10) AS selling_price,
               COALESCE(cost, 5) AS cost, COALESCE(safety_stock_min, 10) AS safety_stock_min,
               COALESCE(reorder_quantity, 50) AS reorder_quantity,
               measurement_unit_id, preferred_supplier_id
        FROM products
        ORDER BY product_id;
    """)
    rows = cur.fetchall()
    cols = [c.name for c in cur.description]
    return [dict(zip(cols, r)) for r in rows]


# ─────────────────────────────────────────────────────────────────────────────
# Step 2: wipe (children first, then prune products down to core)
# ─────────────────────────────────────────────────────────────────────────────

def wipe_operational_tables(cur) -> None:
    """
    Delete every row from every operational table in dependency order.
    NOTE: `products` is handled separately (below) because we keep the core 40.
    """
    for tbl in DELETE_ORDER_CHILDREN_FIRST:
        if not table_exists(cur, tbl):
            logging.debug("table %s does not exist, skipping", tbl)
            continue
        cur.execute(f'DELETE FROM {tbl}')
        logging.info("wiped %-28s (%d rows deleted)", tbl, cur.rowcount)


def prune_products_to_core(cur, core_ids: list[int]) -> None:
    """Remove every product that is NOT in the core-40 set."""
    if not core_ids:
        raise RuntimeError("no core products found — refusing to wipe everything")
    # Use a parameterised ANY so we don't build a 40-element IN list by hand.
    cur.execute(
        "DELETE FROM products WHERE NOT (product_id = ANY(%s))",
        (core_ids,),
    )
    logging.info("pruned products table: %d non-core rows deleted, %d kept",
                 cur.rowcount, len(core_ids))


# ─────────────────────────────────────────────────────────────────────────────
# Step 3: seed — broken into small, auditable stages
# ─────────────────────────────────────────────────────────────────────────────

def seed_product_category(cur, rng, core: list[dict]) -> None:
    cur.execute("SELECT cat_id FROM categories ORDER BY cat_id")
    cats = [r[0] for r in cur.fetchall()]
    if not cats:
        logging.warning("no categories exist; skipping product_category")
        return
    inserts = []
    for p in core:
        picked = rng.sample(cats, k=min(rng.randint(1, 3), len(cats)))
        for c in picked:
            inserts.append((p["product_id"], c))
    psycopg2.extras.execute_values(
        cur,
        "INSERT INTO product_category (product_id, category_id) VALUES %s "
        "ON CONFLICT DO NOTHING",
        inserts,
    )
    logging.info("seeded product_category: %d links (%d products × 1-3 categories)",
                 len(inserts), len(core))


def seed_suppliers_if_empty(cur) -> list[int]:
    cur.execute("SELECT supplier_id FROM supplier ORDER BY supplier_id")
    ids = [r[0] for r in cur.fetchall()]
    if ids:
        return ids
    # Add a small, pharma-realistic batch; enum-safe active_status.
    defaults = [
        ("شركة الأدوية المتحدة",    "01000000001", "united@pharma.eg", "EG", Decimal("4.5"), "EGP"),
        ("مؤسسة الصحة الدوائية",    "01000000002", "sehha@pharma.eg",  "EG", Decimal("4.2"), "EGP"),
        ("شركة النيل للأدوية",      "01000000003", "nile@pharma.eg",   "EG", Decimal("4.0"), "EGP"),
    ]
    psycopg2.extras.execute_values(
        cur,
        "INSERT INTO supplier "
        "(supplier_name, supplier_phone, supplier_email, country, rating, currency, active_status) "
        "VALUES %s",
        [(*d, "ACTIVE") for d in defaults],
        template="(%s,%s,%s,%s,%s,%s,%s::supplier_active_status_t)",
    )
    cur.execute("SELECT supplier_id FROM supplier ORDER BY supplier_id")
    return [r[0] for r in cur.fetchall()]


def seed_supplier_product(cur, rng, core: list[dict], supplier_ids: list[int]) -> None:
    rows = []
    for p in core:
        linked = rng.sample(supplier_ids, k=min(rng.randint(1, 2), len(supplier_ids)))
        for i, sid in enumerate(linked):
            rows.append((
                sid,                                      # supplier_id
                p["product_id"],                          # product_id
                f"{p.get('sku') or ''}-{sid}"[:64],       # supplier_sku
                int(p["cost"] or 1),                      # unit_cost
                rng.randint(3, 21),                       # lead_time_days
                i == 0,                                   # is_preferred (first linked)
            ))
    psycopg2.extras.execute_values(
        cur,
        'INSERT INTO "Supplier_Product" '
        "(supplier_id, product_id, supplier_sku, unit_cost, lead_time_days, is_preferred) "
        "VALUES %s ON CONFLICT DO NOTHING",
        rows,
    )
    logging.info("seeded Supplier_Product: %d supplier-product links", len(rows))


def seed_reorder_levels(cur, core: list[dict]) -> None:
    rows = [(p["product_id"], int(p["safety_stock_min"] or 10)) for p in core]
    psycopg2.extras.execute_values(
        cur,
        "INSERT INTO reorder_level (product_id, reorder_threshold) VALUES %s "
        "ON CONFLICT (product_id) DO NOTHING",
        rows,
    )
    logging.info("seeded reorder_level: %d thresholds (one per product)", len(rows))


def seed_inventory_nodes(cur) -> list[int]:
    cur.execute("SELECT id, name FROM warehouse ORDER BY id")
    whs = cur.fetchall()
    if not whs:
        # Create one so we can place node_stock & stock_request rows.
        cur.execute(
            "INSERT INTO warehouse (name, location) VALUES ('Main Warehouse','Cairo') RETURNING id"
        )
        whs = [(cur.fetchone()[0], "Main Warehouse")]
    node_ids = []
    for wh_id, wh_name in whs:
        for zone in ["Zone-A", "Zone-B"]:
            cur.execute(
                "INSERT INTO inventory_node (name, warehouse_id, location, active) "
                "VALUES (%s, %s, %s, TRUE) RETURNING id",
                (f"{wh_name} / {zone}", wh_id, zone),
            )
            node_ids.append(cur.fetchone()[0])
    logging.info("seeded inventory_node: %d nodes across %d warehouse(s)",
                 len(node_ids), len(whs))
    return node_ids


def seed_shelves(cur, location_ids: list[int], shelves_per_loc: int = 4) -> list[int]:
    rows = []
    for loc_id in location_ids:
        for _ in range(shelves_per_loc):
            rows.append((loc_id, 0, "FIFO"))
    cur.executemany(
        "INSERT INTO shelves (location_id, on_hand_qty, dispatch_method) VALUES (%s,%s,%s)",
        rows,
    )
    cur.execute("SELECT shelf_id FROM shelves ORDER BY shelf_id")
    ids = [r[0] for r in cur.fetchall()]
    logging.info("seeded shelves: %d shelves (%d per location × %d locations)",
                 len(ids), shelves_per_loc, len(location_ids))
    return ids


def seed_batches(cur, rng, core: list[dict], location_ids: list[int],
                 supplier_ids: list[int], batches_per_product: int) -> list[int]:
    rows = []
    today = date.today()
    for p in core:
        for i in range(batches_per_product):
            mfg_days_ago = rng.randint(30, 365)
            shelf_life   = rng.randint(180, 900)
            mfg  = today - timedelta(days=mfg_days_ago)
            exp  = mfg + timedelta(days=shelf_life)
            rcv  = mfg + timedelta(days=rng.randint(5, 30))
            rows.append((
                p["product_id"],                               # product_id
                rng.choice(location_ids),                      # location_id
                rng.choice(BATCH_STOCK_TYPES),                 # stock_type
                rng.randint(20, 500),                          # quantity
                f"B{p['product_id']:05d}-{i:02d}",            # batch_number
                int(p["cost"] or 5),                           # cost
                rng.choice(supplier_ids) if supplier_ids else None,
                mfg, exp, rcv,
            ))
    cur.executemany(
        "INSERT INTO batches "
        "(product_id, location_id, stock_type, quantity, batch_number, cost, "
        " supplier_id, manufacturing_date, expiry_date, receiving_date) "
        "VALUES (%s,%s,%s,%s,%s,%s,%s,%s,%s,%s)",
        rows,
    )
    cur.execute("SELECT batch_id FROM batches ORDER BY batch_id")
    ids = [r[0] for r in cur.fetchall()]
    logging.info("seeded batches: %d rows (%d products × %d batches each)",
                 len(ids), len(core), batches_per_product)
    return ids


def seed_batches_shelves(cur, rng, batch_ids: list[int], shelf_ids: list[int]) -> None:
    if not batch_ids or not shelf_ids:
        return
    rows = []
    for b in batch_ids:
        shelf = rng.choice(shelf_ids)
        rows.append((b, shelf, rng.randint(10, 200), rng.randint(5, 30)))
    cur.executemany(
        "INSERT INTO batches_shelves (batch_id, shelf_id, quantity, threshold) "
        "VALUES (%s,%s,%s,%s)",
        rows,
    )
    logging.info("seeded batches_shelves: %d links", len(rows))


def seed_location_stock_level(cur, rng, core: list[dict], location_ids: list[int]) -> None:
    """
    UNIQUE (product_id, location_id, stock_type) — enforce it client-side so
    the insert never fires a duplicate-key error.
    """
    rows = []
    for p in core:
        for loc in location_ids:
            # 1-2 stock types per (product, location)
            stock_types = rng.sample(["AVAILABLE", "SELLABLE"], k=rng.randint(1, 2))
            for stype in stock_types:
                rows.append((
                    p["product_id"], loc, stype,
                    rng.randint(0, 400),            # on_hand_quantity
                    rng.choice(["FIFO", "FEFO"]),   # dispatch_method
                ))
    psycopg2.extras.execute_values(
        cur,
        "INSERT INTO location_stock_level "
        "(product_id, location_id, stock_type, on_hand_quantity, dispatch_method) "
        "VALUES %s ON CONFLICT (product_id, location_id, stock_type) DO NOTHING",
        rows,
    )
    logging.info("seeded location_stock_level: %d rows", len(rows))


def seed_node_stock(cur, rng, core: list[dict], node_ids: list[int]) -> None:
    """UNIQUE (node_id, product_id) + CHECK available_quantity >= 0."""
    if not node_ids:
        return
    rows = []
    for p in core:
        for n in node_ids:
            rows.append((n, p["product_id"], rng.randint(0, 300)))
    psycopg2.extras.execute_values(
        cur,
        "INSERT INTO node_stock (node_id, product_id, available_quantity) VALUES %s "
        "ON CONFLICT (node_id, product_id) DO NOTHING",
        rows,
    )
    logging.info("seeded node_stock: %d rows", len(rows))


def seed_stock_requests(cur, rng, core: list[dict], node_ids: list[int],
                        count: int) -> None:
    if not node_ids:
        return
    now = datetime.now()
    rows = []
    for _ in range(count):
        p   = rng.choice(core)
        age = timedelta(days=rng.randint(0, 60), hours=rng.randint(0, 23))
        rows.append((
            rng.choice(node_ids), p["product_id"],
            rng.randint(10, 200),                                # requested_quantity > 0 ✅
            rng.choice(SR_STATUSES),
            f"auto-generated demo request for {p['name'][:40]}",
            now - age,
        ))
    cur.executemany(
        "INSERT INTO stock_request "
        "(node_id, product_id, requested_quantity, status, source_description, created_at) "
        "VALUES (%s,%s,%s,%s,%s,%s)",
        rows,
    )
    logging.info("seeded stock_request: %d rows", count)


def seed_replenishment_requests(cur, rng, core: list[dict], location_ids: list[int],
                                supplier_ids: list[int], count: int) -> None:
    now = date.today()
    rows = []
    for _ in range(count):
        p = rng.choice(core)
        rows.append((
            rng.choice(location_ids) if location_ids else None,
            rng.choice(supplier_ids) if supplier_ids else None,
            p["product_id"],
            rng.choice(GENERIC_STATUS_T),
            rng.randint(20, 400),
            now - timedelta(days=rng.randint(0, 45)),
        ))
    cur.executemany(
        "INSERT INTO replenishment_request "
        "(req_loc_id, supplier_id, product_id, status, requested_qty, requested_date) "
        "VALUES (%s,%s,%s,%s::generic_status_t,%s,%s)",
        rows,
    )
    logging.info("seeded replenishment_request: %d rows", count)


def seed_movements(cur, rng, core: list[dict], warehouse_ids: list[int], count: int) -> None:
    if not warehouse_ids:
        return
    now = datetime.now()
    rows = []
    for _ in range(count):
        p   = rng.choice(core)
        src = rng.choice(warehouse_ids)
        dst = rng.choice(warehouse_ids) if len(warehouse_ids) > 1 else src
        rows.append((
            src, dst, p["product_id"], rng.randint(5, 150),
            now - timedelta(days=rng.randint(0, 90)),
        ))
    cur.executemany(
        "INSERT INTO movement "
        "(source_warehouse_id, destination_warehouse_id, product_id, quantity_moved, movement_date) "
        "VALUES (%s,%s,%s,%s,%s)",
        rows,
    )
    logging.info("seeded movement: %d rows", count)


def seed_purchase_orders(cur, rng, core: list[dict], supplier_ids: list[int],
                         user_ids: list[int], po_count: int) -> list[int]:
    today = date.today()
    po_ids = []
    for i in range(po_count):
        sup = rng.choice(supplier_ids) if supplier_ids else None
        usr = rng.choice(user_ids) if user_ids else None
        order_date = today - timedelta(days=rng.randint(0, 90))
        exp_date   = order_date + timedelta(days=rng.randint(7, 30))
        cur.execute(
            "INSERT INTO purchase_order "
            "(po_number, order_date, expected_date, supplier_id, requested_by, status, total_amount) "
            "VALUES (%s,%s,%s,%s,%s,%s::generic_status_t,%s) RETURNING po_id",
            (
                f"PO-{order_date.strftime('%Y%m%d')}-{i+1:04d}",
                order_date, exp_date, sup, usr,
                rng.choice(GENERIC_STATUS_T),
                rng.randint(500, 10000),
            ),
        )
        po_id = cur.fetchone()[0]
        po_ids.append(po_id)

        # 2-6 line items per PO, ALL from core-40
        picks = rng.sample(core, k=min(rng.randint(2, 6), len(core)))
        line_rows = [
            (po_id, p["product_id"],
             int(p["cost"] or 5),
             rng.randint(10, 200),
             Decimal(str(round(rng.uniform(0, 0.15), 2))))
            for p in picks
        ]
        psycopg2.extras.execute_values(
            cur,
            'INSERT INTO "PO_items" (po_id, prod_id, unit_price, qty_orderd, discount) VALUES %s',
            line_rows,
        )
    logging.info("seeded purchase_order: %d POs + lines", po_count)
    return po_ids


def seed_rfqs_with_quotations(cur, rng, core: list[dict], supplier_ids: list[int],
                              user_ids: list[int], rfq_count: int) -> None:
    today = date.today()
    for i in range(rfq_count):
        cur.execute(
            "INSERT INTO request_for_quotation (user_id, created_date, status) "
            "VALUES (%s,%s,%s::generic_status_t) RETURNING rfq_id",
            (
                rng.choice(user_ids) if user_ids else None,
                today - timedelta(days=rng.randint(0, 45)),
                rng.choice(GENERIC_STATUS_T),
            ),
        )
        rfq_id = cur.fetchone()[0]
        # 2-5 items on the RFQ — all from core-40
        items = rng.sample(core, k=min(rng.randint(2, 5), len(core)))
        cur.executemany(
            "INSERT INTO rfq_items (rfq_id, product_id, qty) VALUES (%s,%s,%s)",
            [(rfq_id, p["product_id"], rng.randint(20, 300)) for p in items],
        )
        # 1-3 quotations from different suppliers
        quote_suppliers = rng.sample(supplier_ids, k=min(len(supplier_ids), rng.randint(1, 3))) \
            if supplier_ids else [None]
        for sup in quote_suppliers:
            # find supplier name
            sup_name = None
            if sup is not None:
                cur.execute("SELECT supplier_name FROM supplier WHERE supplier_id=%s", (sup,))
                row = cur.fetchone()
                sup_name = row[0] if row else None
            subtotal = Decimal(0)
            line_payload = []
            for p in items:
                qty   = rng.randint(20, 300)
                price = Decimal(str(round(rng.uniform(4, 80), 2)))
                total = (qty * price).quantize(Decimal("0.01"))
                subtotal += total
                line_payload.append((p, qty, price, total))
            tax  = (subtotal * Decimal("0.14")).quantize(Decimal("0.01"))
            grand = subtotal + tax
            cur.execute(
                "INSERT INTO rfq_quotation "
                "(rfq_id, supplier_id, supplier_name, rfq_number, quotation_date, currency, "
                " subtotal, tax, grand_total, delivery_lead_time_days) "
                "VALUES (%s,%s,%s,%s,%s,%s,%s,%s,%s,%s) RETURNING quotation_id",
                (rfq_id, sup, sup_name,
                 f"RFQ-{rfq_id:05d}",
                 today - timedelta(days=rng.randint(0, 20)),
                 "EGP", subtotal, tax, grand, rng.randint(3, 21)),
            )
            quote_id = cur.fetchone()[0]
            cur.executemany(
                "INSERT INTO rfq_quotation_item "
                "(quotation_id, product_name, product_id, quantity, unit_price, total_price) "
                "VALUES (%s,%s,%s,%s,%s,%s)",
                [(quote_id, p["name"][:255], p["product_id"], qty, price, total)
                 for (p, qty, price, total) in line_payload],
            )
    logging.info("seeded RFQs: %d (with items + quotations)", rfq_count)


def seed_goods_receipts(cur, rng, core: list[dict], po_ids: list[int],
                        supplier_ids: list[int], warehouse_ids: list[int],
                        user_ids: list[int], count: int) -> list[int]:
    if not warehouse_ids:
        return []
    now = datetime.now()
    gr_ids = []
    for i in range(count):
        cur.execute(
            "INSERT INTO goods_receipt "
            "(po_id, supplier_id, warehouse_id, created_by_user_id, status, received_at) "
            "VALUES (%s,%s,%s,%s,%s,%s) RETURNING id",
            (
                rng.choice(po_ids) if po_ids and rng.random() < 0.85 else None,
                rng.choice(supplier_ids) if supplier_ids else None,
                rng.choice(warehouse_ids),
                rng.choice(user_ids) if user_ids else None,
                rng.choice(GR_STATUSES),
                now - timedelta(days=rng.randint(0, 30), hours=rng.randint(0, 23)),
            ),
        )
        gr_id = cur.fetchone()[0]
        gr_ids.append(gr_id)
        # 2-5 lines, all core-40
        picks = rng.sample(core, k=min(rng.randint(2, 5), len(core)))
        lines = []
        for p in picks:
            ordered = rng.randint(50, 300)
            received = ordered - rng.randint(0, 10)  # slight variance is realistic
            lines.append((gr_id, p["product_id"],
                          f"LOT-{gr_id:05d}-{p['product_id']:05d}",
                          date.today() + timedelta(days=rng.randint(180, 900)),
                          ordered, max(1, received)))
        cur.executemany(
            "INSERT INTO goods_receipt_line "
            "(goods_receipt_id, product_id, batch_number, expiry_date, ordered_quantity, qty_received) "
            "VALUES (%s,%s,%s,%s,%s,%s)",
            lines,
        )
        # inspection record for ~60% of receipts
        if rng.random() < 0.6:
            cur.execute(
                "INSERT INTO inspection_record "
                "(goods_receipt_id, inspected_by_user_id, status, inspected_at, notes) "
                "VALUES (%s,%s,%s,%s,%s)",
                (
                    gr_id,
                    rng.choice(user_ids) if user_ids else None,
                    rng.choice(INSPECTION_STATUSES),
                    now - timedelta(days=rng.randint(0, 5)),
                    "Routine QA sample — demo data",
                ),
            )
    logging.info("seeded goods_receipt: %d (with lines + inspections)", count)
    return gr_ids


def seed_warehouse_and_stock_transfers(cur, rng, core: list[dict],
                                       warehouse_ids: list[int], count: int) -> None:
    if len(warehouse_ids) < 2:
        # Need two warehouses for a transfer. Reuse one called 'Satellite
        # Warehouse' if it's already there (prior run of this script);
        # otherwise create it. UNIQUE(warehouse.name) makes this idempotent.
        cur.execute("SELECT id FROM warehouse WHERE name='Satellite Warehouse'")
        row = cur.fetchone()
        if row:
            warehouse_ids = list(warehouse_ids) + [row[0]]
        else:
            cur.execute(
                "INSERT INTO warehouse (name, location, capacity) "
                "VALUES ('Satellite Warehouse','Alexandria', 5000) RETURNING id"
            )
            warehouse_ids = list(warehouse_ids) + [cur.fetchone()[0]]
    today = date.today()
    for _ in range(count):
        src, dst = rng.sample(warehouse_ids, 2)
        cur.execute(
            "INSERT INTO warehouse_transfer "
            "(source_warehouse_id, destination_warehouse_id, transfer_date, total_quantity, status) "
            "VALUES (%s,%s,%s,%s,%s) RETURNING id",
            (src, dst, today - timedelta(days=rng.randint(0, 60)),
             rng.randint(50, 500), rng.choice(WT_STATUSES)),
        )
        wt_id = cur.fetchone()[0]
        picks = rng.sample(core, k=min(rng.randint(2, 4), len(core)))
        cur.executemany(
            "INSERT INTO transfer_item "
            "(warehouse_transfer_id, product_id, batch_number, quantity) "
            "VALUES (%s,%s,%s,%s)",
            [(wt_id, p["product_id"],
              f"LOT-{wt_id:05d}-{p['product_id']:05d}",
              rng.randint(5, 100))
             for p in picks],
        )
        # companion stock_transfer entry
        cur.execute(
            "INSERT INTO stock_transfer "
            "(source_warehouse_id, destination_warehouse_id, transfer_date, quantity_transferred) "
            "VALUES (%s,%s,%s,%s)",
            (src, dst, today - timedelta(days=rng.randint(0, 60)), rng.randint(20, 300)),
        )
    logging.info("seeded warehouse_transfer + stock_transfer: %d pairs", count)


def seed_sales(cur, rng, core: list[dict], batch_ids: list[int],
               location_ids: list[int], user_ids: list[int], count: int) -> None:
    """
    sale_transaction_item must reference batches when batch_id isn't null; we
    already wiped+reseeded batches so any id from batch_ids is safe.
    """
    if not location_ids:
        return
    now = datetime.now()
    for i in range(count):
        subtotal = Decimal(0)
        picks = rng.sample(core, k=min(rng.randint(1, 4), len(core)))
        item_payload = []
        for p in picks:
            qty   = rng.randint(1, 10)
            price = Decimal(str(int(p["selling_price"] or 10)))
            disc  = Decimal(str(round(rng.uniform(0, 0.12), 2)))
            total = (qty * price * (Decimal(1) - disc)).quantize(Decimal("0.01"))
            subtotal += total
            item_payload.append((p, qty, price, disc, total))
        discount = (subtotal * Decimal(str(round(rng.uniform(0, 0.05), 2)))).quantize(Decimal("0.01"))
        net      = (subtotal - discount).quantize(Decimal("0.01"))
        cur.execute(
            "INSERT INTO sale_transaction "
            "(location_id, cashier_id, payment_method, status, total_amount, discount, "
            " net_amount, transaction_timestamp) "
            "VALUES (%s,%s,%s,%s,%s,%s,%s,%s) RETURNING sale_id",
            (
                rng.choice(location_ids),
                rng.choice(user_ids) if user_ids else None,
                rng.choice(PAYMENT_METHODS),
                rng.choice(ST_STATUSES),
                subtotal, discount, net,
                now - timedelta(days=rng.randint(0, 120), hours=rng.randint(0, 23)),
            ),
        )
        sale_id = cur.fetchone()[0]
        cur.executemany(
            "INSERT INTO sale_transaction_item "
            "(sale_id, product_id, batch_id, quantity_sold, unit_price, discount, line_total) "
            "VALUES (%s,%s,%s,%s,%s,%s,%s)",
            [(sale_id, p["product_id"],
              rng.choice(batch_ids) if batch_ids and rng.random() < 0.7 else None,
              qty, price, disc, total)
             for (p, qty, price, disc, total) in item_payload],
        )
    logging.info("seeded sale_transaction: %d (with items)", count)


def seed_inventory_alerts(cur, rng, core: list[dict], batch_ids: list[int], count: int) -> None:
    now = datetime.now()
    rows = []
    for _ in range(count):
        p = rng.choice(core)
        rows.append((
            rng.choice(ALERT_TYPES),
            p["product_id"],
            rng.choice(batch_ids) if batch_ids and rng.random() < 0.5 else None,
            f"Auto demo alert for {p['name'][:80]}",
            rng.random() < 0.3,
            now - timedelta(days=rng.randint(0, 30)),
        ))
    cur.executemany(
        "INSERT INTO inventory_alert "
        "(alert_type, product_id, batch_id, message, read_flag, created_at) "
        "VALUES (%s,%s,%s,%s,%s,%s)",
        rows,
    )
    logging.info("seeded inventory_alert: %d rows", count)


# ─────────────────────────────────────────────────────────────────────────────
# Orchestration
# ─────────────────────────────────────────────────────────────────────────────

def run(args) -> int:
    logging.basicConfig(
        level=logging.DEBUG if args.verbose else logging.INFO,
        format="%(asctime)s %(levelname)-5s %(message)s",
        datefmt="%H:%M:%S",
    )
    rng = random.Random(args.seed)

    conn = psycopg2.connect(
        user=args.db_user, password=args.db_pass, **parse_jdbc_url(args.db_url),
    )
    conn.autocommit = False
    try:
        with conn.cursor() as cur:
            # ── Step 1: fetch core products ─────────────────────────────────
            core = fetch_core_products(cur)
            core_ids = [p["product_id"] for p in core]
            logging.info("identified %d core products (expected 40)", len(core))
            if not core:
                logging.error("products table is empty — run the top-40 ingestion first.")
                return 1
            if len(core) != 40:
                logging.warning("⚠ products table has %d rows (not exactly 40). "
                                "Proceeding with what's there.", len(core))

            # Pull reference entities we'll need throughout
            cur.execute("SELECT location_id FROM location ORDER BY location_id")
            location_ids = [r[0] for r in cur.fetchall()]
            cur.execute("SELECT id FROM warehouse ORDER BY id")
            warehouse_ids = [r[0] for r in cur.fetchall()]
            cur.execute("SELECT user_id FROM users ORDER BY user_id")
            user_ids = [r[0] for r in cur.fetchall()]

            # Row-count snapshot before wipe (for the report at the end)
            counts_before = {
                t: table_count(cur, t)
                for t in DELETE_ORDER_CHILDREN_FIRST
                if table_exists(cur, t)
            }

            if args.dry_run:
                logging.info("--- DRY RUN: tables that WOULD be wiped ---")
                for t, c in counts_before.items():
                    logging.info("  %-30s  %d rows", t.strip('"'), c)
                non_core = table_count(cur, "products") - len(core_ids)  # always 0 here
                logging.info("products: would keep %d rows, delete %d", len(core_ids), non_core)
                logging.info(
                    "would then seed ~%d sales, %d POs, %d RFQs, %d movements, "
                    "%d goods receipts, %d transfers, %d×%d batches, %d alerts, %d stock requests",
                    args.sales, args.purchase_orders, args.rfqs, args.movements,
                    args.goods_receipts, args.transfers,
                    len(core_ids), args.batches_per_product, args.alerts, args.stock_requests,
                )
                conn.rollback()
                return 0

            # ── Step 2: wipe (children first) ───────────────────────────────
            logging.info("── WIPE (children first) ──")
            wipe_operational_tables(cur)
            prune_products_to_core(cur, core_ids)

            # ── Step 3: seed everything, drawing only from core_ids ─────────
            logging.info("── SEED (core-40-only product references) ──")

            # Re-read core in case their pk changed (it didn't, but be defensive)
            core = fetch_core_products(cur)

            supplier_ids   = seed_suppliers_if_empty(cur)
            seed_product_category(cur, rng, core)
            seed_supplier_product(cur, rng, core, supplier_ids)
            seed_reorder_levels(cur, core)

            node_ids  = seed_inventory_nodes(cur)
            shelf_ids = seed_shelves(cur, location_ids)

            batch_ids = seed_batches(cur, rng, core, location_ids, supplier_ids,
                                     batches_per_product=args.batches_per_product)
            seed_batches_shelves(cur, rng, batch_ids, shelf_ids)

            seed_location_stock_level(cur, rng, core, location_ids)
            seed_node_stock(cur, rng, core, node_ids)
            seed_stock_requests(cur, rng, core, node_ids, count=args.stock_requests)
            seed_replenishment_requests(cur, rng, core, location_ids, supplier_ids,
                                        count=args.stock_requests)
            seed_movements(cur, rng, core, warehouse_ids, count=args.movements)

            # Refresh warehouse_ids (we may have inserted a second warehouse)
            cur.execute("SELECT id FROM warehouse ORDER BY id")
            warehouse_ids = [r[0] for r in cur.fetchall()]

            po_ids = seed_purchase_orders(cur, rng, core, supplier_ids, user_ids,
                                          po_count=args.purchase_orders)
            seed_rfqs_with_quotations(cur, rng, core, supplier_ids, user_ids,
                                      rfq_count=args.rfqs)
            seed_goods_receipts(cur, rng, core, po_ids, supplier_ids, warehouse_ids,
                                user_ids, count=args.goods_receipts)
            seed_warehouse_and_stock_transfers(cur, rng, core, warehouse_ids,
                                               count=args.transfers)
            seed_sales(cur, rng, core, batch_ids, location_ids, user_ids,
                       count=args.sales)
            seed_inventory_alerts(cur, rng, core, batch_ids, count=args.alerts)

            # ── Summary ──────────────────────────────────────────────────────
            logging.info("── VERIFICATION ──")
            verify_tables = DELETE_ORDER_CHILDREN_FIRST + ["products"]
            for t in verify_tables:
                if table_exists(cur, t):
                    logging.info("  %-30s  %d rows", t.strip('"'), table_count(cur, t))

        conn.commit()
        logging.info("✅ committed. seed complete.")
        return 0

    except Exception:
        conn.rollback()
        logging.exception("❌ FAILED — transaction rolled back, DB untouched")
        return 1
    finally:
        conn.close()


# ─────────────────────────────────────────────────────────────────────────────
# CLI
# ─────────────────────────────────────────────────────────────────────────────

def main() -> int:
    p = argparse.ArgumentParser(
        description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter,
    )
    p.add_argument("--dry-run", action="store_true", help="Preview only; no DB writes.")
    p.add_argument("--seed",    type=int, default=42, help="RNG seed for reproducibility.")
    p.add_argument("--db-url",  default=DEFAULT_DB_URL,  help="Spring-style JDBC URL.")
    p.add_argument("--db-user", default=DEFAULT_DB_USER)
    p.add_argument("--db-pass", default=DEFAULT_DB_PASS)
    p.add_argument("--verbose", "-v", action="store_true")

    p.add_argument("--sales",               type=int, default=80,
                   help="# sale_transaction rows (default 80).")
    p.add_argument("--purchase-orders",     type=int, default=20,
                   help="# purchase_order rows (default 20).")
    p.add_argument("--rfqs",                type=int, default=6,
                   help="# request_for_quotation rows (default 6).")
    p.add_argument("--movements",           type=int, default=50,
                   help="# movement rows (default 50).")
    p.add_argument("--goods-receipts",      type=int, default=15,
                   help="# goods_receipt rows (default 15).")
    p.add_argument("--transfers",           type=int, default=8,
                   help="# warehouse_transfer rows, with companion stock_transfer (default 8).")
    p.add_argument("--batches-per-product", type=int, default=3,
                   help="# batches per core product (default 3 → 120 batches for 40 products).")
    p.add_argument("--alerts",              type=int, default=25,
                   help="# inventory_alert rows (default 25).")
    p.add_argument("--stock-requests",      type=int, default=20,
                   help="# stock_request AND replenishment_request rows each (default 20).")

    args = p.parse_args()
    return run(args)


if __name__ == "__main__":
    sys.exit(main())
