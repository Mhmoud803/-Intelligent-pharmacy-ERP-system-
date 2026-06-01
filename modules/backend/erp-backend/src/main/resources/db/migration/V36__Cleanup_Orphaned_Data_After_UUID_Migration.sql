-- ─────────────────────────────────────────────────────────────────────────────
-- V36: Cleanup Orphaned Data After UUID Migration
-- ─────────────────────────────────────────────────────────────────────────────
-- The V26 and V27 migrations dropped and recreated foreign keys (like product_id)
-- as UUIDs, which left existing seeded rows with NULL values for these critical
-- relationships. This script cleans up those orphaned records to prevent
-- NullPointerExceptions during application runtime.
-- ─────────────────────────────────────────────────────────────────────────────

-- 1. Transfers
DELETE FROM transfer_item WHERE product_id IS NULL;
DELETE FROM warehouse_transfer WHERE id NOT IN (SELECT warehouse_transfer_id FROM transfer_item);

DELETE FROM stock_transfer WHERE product_id IS NULL;

-- 2. Receipts
DELETE FROM goods_receipt_line WHERE product_id IS NULL;
DELETE FROM goods_receipt WHERE id NOT IN (SELECT goods_receipt_id FROM goods_receipt_line);

DELETE FROM receipt_lines WHERE product_id IS NULL OR batch_id IS NULL;
DELETE FROM receipts WHERE receipt_id NOT IN (SELECT receipt_id FROM receipt_lines);

-- 3. Inventory Levels
DELETE FROM node_stock WHERE product_id IS NULL;

-- 4. Sales & POS
DELETE FROM sale_transaction_item WHERE product_id IS NULL OR batch_id IS NULL;
DELETE FROM sale_transaction WHERE sale_id NOT IN (SELECT sale_id FROM sale_transaction_item);

-- 5. Purchasing & RFQ
DELETE FROM purchase_order_lines WHERE product_id IS NULL;
DELETE FROM purchase_orders WHERE po_id NOT IN (SELECT po_id FROM purchase_order_lines);
DELETE FROM warehouse_purchase_order WHERE product_id IS NULL;

DELETE FROM rfq_items WHERE product_id IS NULL;
DELETE FROM rfq_quotation_item WHERE product_id IS NULL;

-- 6. Other Logs & Minor Tables
DELETE FROM product_audit_log WHERE product_id IS NULL;
DELETE FROM product_category WHERE product_id IS NULL;
DELETE FROM products_ingredients WHERE product_id IS NULL;
DELETE FROM reorder_level WHERE product_id IS NULL;
DELETE FROM replenishment_request WHERE product_id IS NULL;
DELETE FROM movement WHERE product_id IS NULL;
