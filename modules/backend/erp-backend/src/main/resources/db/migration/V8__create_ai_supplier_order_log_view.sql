-- V8: Expose purchases history to the AI analytics service as a read-only view.
--
-- The Python AI service (Ai/pharmacy-supplier-recommendation-system/src/db_loader.py)
-- expects a table/view named `ai_supplier_order_log` with a specific column set.
-- Instead of maintaining a physical table with a sync job, we project it live
-- from the real purchases tables so the AI always scores suppliers on current
-- PO + goods-receipt history.
--
-- Columns returned (one row per PO line item):
--   supplier_id           BIGINT      — FK to supplier
--   product_id            INTEGER     — FK to products
--   order_date            DATE        — PO.order_date
--   expected_date         DATE        — PO.expected_date (may be NULL)
--   actual_delivery_date  DATE        — most recent goods_receipt.received_at::date, or NULL
--   units_ordered         INTEGER     — PO_items.qty_orderd, >= 1
--   units_received        INTEGER     — SUM(goods_receipt_line.qty_received), >= 0
--   defective_units       INTEGER     — GREATEST(ordered - received, 0) as proxy
--   unit_price            NUMERIC     — PO_items.unit_price (>= 0.01)
--
-- Only POs with status in ('APPROVED','CLOSED','OPEN') are included so that
-- DRAFT / CANCELLED / REJECTED orders don't pollute supplier KPIs.

CREATE OR REPLACE VIEW ai_supplier_order_log AS
WITH po_delivery AS (
    -- One row per (po_id) with the most recent receipt date, if any.
    SELECT
        gr.po_id,
        MAX(gr.received_at)::date AS actual_delivery_date
    FROM goods_receipt gr
    WHERE gr.po_id IS NOT NULL
    GROUP BY gr.po_id
),
po_line_receipts AS (
    -- Total received qty per (po_id, product_id) across all its receipts.
    SELECT
        gr.po_id,
        grl.product_id,
        SUM(COALESCE(grl.qty_received, 0))::integer AS qty_received
    FROM goods_receipt gr
    JOIN goods_receipt_line grl ON grl.goods_receipt_id = gr.id
    WHERE gr.po_id IS NOT NULL
    GROUP BY gr.po_id, grl.product_id
)
SELECT
    po.supplier_id                                              AS supplier_id,
    poi.prod_id                                                 AS product_id,
    po.order_date                                               AS order_date,
    po.expected_date                                            AS expected_date,
    pd.actual_delivery_date                                     AS actual_delivery_date,
    GREATEST(COALESCE(poi.qty_orderd, 1), 1)::integer           AS units_ordered,
    COALESCE(plr.qty_received, 0)::integer                      AS units_received,
    GREATEST(
        COALESCE(poi.qty_orderd, 0) - COALESCE(plr.qty_received, 0),
        0
    )::integer                                                  AS defective_units,
    GREATEST(COALESCE(poi.unit_price, 0), 1)::numeric(19,2)     AS unit_price
FROM purchase_order po
JOIN "PO_items"    poi ON poi.po_id = po.po_id
LEFT JOIN po_delivery      pd  ON pd.po_id  = po.po_id
LEFT JOIN po_line_receipts plr ON plr.po_id = po.po_id
                              AND plr.product_id = poi.prod_id
WHERE po.supplier_id IS NOT NULL
  AND po.status IN ('APPROVED'::generic_status_t,
                    'CLOSED'::generic_status_t,
                    'OPEN'::generic_status_t);

COMMENT ON VIEW ai_supplier_order_log IS
    'Read-only projection of purchases history for the AI recommendation service. '
    'One row per (PO, product). Derives actual_delivery_date from goods_receipt and '
    'units_received from goods_receipt_line. See V8 migration for details.';
