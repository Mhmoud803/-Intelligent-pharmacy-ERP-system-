-- V47__Reset_Transactional_Data_For_Testing.sql
-- Wipes all transactional data to prepare for clean POS and FEFO testing.
-- Preserves Master Data (Products, Suppliers, Locations, Categories, Users, etc.)
-- Table names verified against live DB schema on 2026-06-01.

-- 1. Wipe RFQ Data
TRUNCATE TABLE rfq_items, rfq_invited_suppliers, rfq_quotation_item, rfq_quotation, request_for_quotation CASCADE;

-- 2. Wipe Purchase Orders Data (both legacy and active tables)
TRUNCATE TABLE po_items, purchase_order_lines, receipt_lines, receipts, goods_receipt_line, goods_receipt CASCADE;
TRUNCATE TABLE purchase_return_items, purchase_return CASCADE;
TRUNCATE TABLE purchase_orders, purchase_order CASCADE;

-- 3. Wipe Inventory and Warehouse Transactions
TRUNCATE TABLE batches_shelves, batches CASCADE;
TRUNCATE TABLE pharmacy_inventory CASCADE;
TRUNCATE TABLE transfer_item, stock_transfer CASCADE;
TRUNCATE TABLE warehouse_return_item, warehouse_return CASCADE;
TRUNCATE TABLE warehouse_stock_request, stock_request CASCADE;
TRUNCATE TABLE replenishment_request CASCADE;
TRUNCATE TABLE internal_return CASCADE;
TRUNCATE TABLE movement CASCADE;
TRUNCATE TABLE batch_transaction_log CASCADE;
TRUNCATE TABLE stock_level_transaction CASCADE;
TRUNCATE TABLE missing_product_log CASCADE;

-- 4. Reset Stock Levels (Do NOT delete rows, just zero out quantities)
UPDATE stock_level
SET on_hand_quantity = 0;