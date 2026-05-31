-- V27: Migrate all remaining INTEGER FK columns to UUID across the schema
-- PostgreSQL cannot cast INTEGER → UUID directly, so we DROP and re-ADD each column.
-- All existing data in these FK columns will be lost (they reference old integer PKs
-- that no longer exist after the UUID migration in V24).

-- ── Step 0: Drop dependent views before altering their source columns ─────────
DROP VIEW IF EXISTS ai_supplier_order_log;

-- ── "PO_items" (quoted/case-sensitive table used by the view) ────────────────
-- V26 already migrated the lowercase po_items table; this handles the quoted one.
ALTER TABLE "PO_items" DROP COLUMN IF EXISTS prod_id;
ALTER TABLE "PO_items" ADD COLUMN prod_id UUID;

-- ── batches_shelves ──────────────────────────────────────────────────────────
ALTER TABLE batches_shelves DROP COLUMN IF EXISTS batch_id;
ALTER TABLE batches_shelves ADD COLUMN batch_id UUID;

-- shelf_id stays INTEGER — Shelf entity still uses Integer PK
-- (no change needed for batches_shelves.shelf_id)

-- ── batch_transaction_log ────────────────────────────────────────────────────
ALTER TABLE batch_transaction_log DROP COLUMN IF EXISTS batch_id;
ALTER TABLE batch_transaction_log ADD COLUMN batch_id UUID;

-- ── batches (supplier_id stays INTEGER — Supplier entity still uses Long) ────
-- No change needed for batches.supplier_id

-- ── goods_receipt_line ───────────────────────────────────────────────────────
ALTER TABLE goods_receipt_line DROP COLUMN IF EXISTS product_id;
ALTER TABLE goods_receipt_line ADD COLUMN product_id UUID;

-- ── inventory_alert ──────────────────────────────────────────────────────────
ALTER TABLE inventory_alert DROP COLUMN IF EXISTS batch_id;
ALTER TABLE inventory_alert ADD COLUMN batch_id UUID;

ALTER TABLE inventory_alert DROP COLUMN IF EXISTS product_id;
ALTER TABLE inventory_alert ADD COLUMN product_id UUID;

-- ── movement ─────────────────────────────────────────────────────────────────
ALTER TABLE movement DROP COLUMN IF EXISTS product_id;
ALTER TABLE movement ADD COLUMN product_id UUID;

-- ── node_stock ───────────────────────────────────────────────────────────────
ALTER TABLE node_stock DROP COLUMN IF EXISTS product_id;
ALTER TABLE node_stock ADD COLUMN product_id UUID;

-- ── product_audit_log ────────────────────────────────────────────────────────
ALTER TABLE product_audit_log DROP COLUMN IF EXISTS product_id;
ALTER TABLE product_audit_log ADD COLUMN product_id UUID;

-- ── product_category ─────────────────────────────────────────────────────────
ALTER TABLE product_category DROP COLUMN IF EXISTS product_id;
ALTER TABLE product_category ADD COLUMN product_id UUID;

-- ── products_ingredients ─────────────────────────────────────────────────────
ALTER TABLE products_ingredients DROP COLUMN IF EXISTS product_id;
ALTER TABLE products_ingredients ADD COLUMN product_id UUID;

-- ── purchase_order_lines ──────────────────────────────────────────────────────
ALTER TABLE purchase_order_lines DROP COLUMN IF EXISTS product_id;
ALTER TABLE purchase_order_lines ADD COLUMN product_id UUID;

-- ── receipt_lines ─────────────────────────────────────────────────────────────
ALTER TABLE receipt_lines DROP COLUMN IF EXISTS batch_id;
ALTER TABLE receipt_lines ADD COLUMN batch_id UUID;

ALTER TABLE receipt_lines DROP COLUMN IF EXISTS product_id;
ALTER TABLE receipt_lines ADD COLUMN product_id UUID;

-- ── reorder_level ─────────────────────────────────────────────────────────────
ALTER TABLE reorder_level DROP COLUMN IF EXISTS product_id;
ALTER TABLE reorder_level ADD COLUMN product_id UUID;

-- ── replenishment_request ─────────────────────────────────────────────────────
ALTER TABLE replenishment_request DROP COLUMN IF EXISTS product_id;
ALTER TABLE replenishment_request ADD COLUMN product_id UUID;

-- ── rfq_items ─────────────────────────────────────────────────────────────────
ALTER TABLE rfq_items DROP COLUMN IF EXISTS product_id;
ALTER TABLE rfq_items ADD COLUMN product_id UUID;

-- ── rfq_quotation_item ────────────────────────────────────────────────────────
ALTER TABLE rfq_quotation_item DROP COLUMN IF EXISTS product_id;
ALTER TABLE rfq_quotation_item ADD COLUMN product_id UUID;

-- ── sale_transaction ──────────────────────────────────────────────────────────
ALTER TABLE sale_transaction DROP COLUMN IF EXISTS location_id;
ALTER TABLE sale_transaction ADD COLUMN location_id UUID;

-- ── sale_transaction_item ─────────────────────────────────────────────────────
ALTER TABLE sale_transaction_item DROP COLUMN IF EXISTS batch_id;
ALTER TABLE sale_transaction_item ADD COLUMN batch_id UUID;

ALTER TABLE sale_transaction_item DROP COLUMN IF EXISTS product_id;
ALTER TABLE sale_transaction_item ADD COLUMN product_id UUID;

-- ── stock_transfer ────────────────────────────────────────────────────────────
ALTER TABLE stock_transfer DROP COLUMN IF EXISTS product_id;
ALTER TABLE stock_transfer ADD COLUMN product_id UUID;

-- ── transfer_item ─────────────────────────────────────────────────────────────
ALTER TABLE transfer_item DROP COLUMN IF EXISTS product_id;
ALTER TABLE transfer_item ADD COLUMN product_id UUID;

-- ── users ────────────────────────────────────────────────────────────────────
ALTER TABLE users DROP COLUMN IF EXISTS location_id;
ALTER TABLE users ADD COLUMN location_id UUID;

-- ── warehouse ────────────────────────────────────────────────────────────────
ALTER TABLE warehouse DROP COLUMN IF EXISTS location_id;
ALTER TABLE warehouse ADD COLUMN location_id UUID;

-- ── warehouse_purchase_order ──────────────────────────────────────────────────
ALTER TABLE warehouse_purchase_order DROP COLUMN IF EXISTS product_id;
ALTER TABLE warehouse_purchase_order ADD COLUMN product_id UUID;

-- ── Step Last: Recreate ai_supplier_order_log view with UUID-compatible types ─
-- After migration, poi.prod_id and grl.product_id are both UUID.
-- The join condition plr.product_id = poi.prod_id now compares UUID = UUID.
-- supplier_id and product_id are exposed as-is (UUID) from their source columns.
CREATE VIEW ai_supplier_order_log AS
WITH po_delivery AS (
    SELECT gr.po_id,
           max(gr.received_at)::date AS actual_delivery_date
      FROM goods_receipt gr
     WHERE gr.po_id IS NOT NULL
     GROUP BY gr.po_id
),
po_line_receipts AS (
    SELECT gr.po_id,
           grl.product_id,
           sum(COALESCE(grl.qty_received, 0))::integer AS qty_received
      FROM goods_receipt gr
      JOIN goods_receipt_line grl ON grl.goods_receipt_id = gr.id
     WHERE gr.po_id IS NOT NULL
     GROUP BY gr.po_id, grl.product_id
)
SELECT
    po.supplier_id,
    poi.prod_id                                                          AS product_id,
    po.order_date,
    po.expected_date,
    pd.actual_delivery_date,
    GREATEST(COALESCE(poi.qty_orderd, 1), 1)                            AS units_ordered,
    COALESCE(plr.qty_received, 0)                                       AS units_received,
    GREATEST(COALESCE(poi.qty_orderd, 0) - COALESCE(plr.qty_received, 0), 0) AS defective_units,
    GREATEST(COALESCE(poi.unit_price, 0), 1)::numeric(19,2)             AS unit_price
FROM purchase_order po
JOIN "PO_items" poi ON poi.po_id = po.po_id
LEFT JOIN po_delivery pd ON pd.po_id = po.po_id
LEFT JOIN po_line_receipts plr
       ON plr.po_id = po.po_id
      AND plr.product_id = poi.prod_id
WHERE po.supplier_id IS NOT NULL
  AND po.status = ANY (ARRAY[
      'APPROVED'::generic_status_t,
      'CLOSED'::generic_status_t,
      'OPEN'::generic_status_t
  ]);
