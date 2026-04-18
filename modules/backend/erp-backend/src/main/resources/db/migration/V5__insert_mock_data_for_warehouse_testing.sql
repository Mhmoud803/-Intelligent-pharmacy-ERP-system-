-- ============================================================
-- V5: Mock Data for Warehouse Receipt Testing
-- Inserts: warehouses, suppliers, products, users,
--          purchase orders (APPROVED + CLOSED/COMPLETED),
--          PO items, reorder levels
-- All inserts are idempotent (ON CONFLICT DO NOTHING or
-- WHERE NOT EXISTS guards).
-- ============================================================

-- ─── 1. Warehouses ──────────────────────────────────────────

INSERT INTO warehouse (name, location, capacity, location_id)
VALUES
    ('المستودع الرئيسي', 'المبنى الرئيسي - الطابق الأرضي', 5000,
     (SELECT location_id FROM location WHERE location_name = 'Main Warehouse' LIMIT 1)),
    ('مستودع الفرع',    'الفرع الشرقي - منطقة التخزين',  2000,
     (SELECT location_id FROM location WHERE location_name = 'Downtown Pharmacy' LIMIT 1))
ON CONFLICT (name) DO NOTHING;

-- Ensure location_id is set even if warehouses already existed
UPDATE warehouse SET location_id = (SELECT location_id FROM location WHERE location_name = 'Main Warehouse' LIMIT 1)
WHERE name = 'المستودع الرئيسي' AND location_id IS NULL;

UPDATE warehouse SET location_id = (SELECT location_id FROM location WHERE location_name = 'Downtown Pharmacy' LIMIT 1)
WHERE name = 'مستودع الفرع' AND location_id IS NULL;


-- ─── 2. Suppliers ───────────────────────────────────────────

INSERT INTO supplier (supplier_name, supplier_phone, supplier_email, country, currency)
SELECT 'شركة النور للأدوية', '+966501234567', 'info@noor-pharma.com', 'السعودية', 'SAR'
WHERE NOT EXISTS (SELECT 1 FROM supplier WHERE supplier_name = 'شركة النور للأدوية');

INSERT INTO supplier (supplier_name, supplier_phone, supplier_email, country, currency)
SELECT 'شركة الحياة الطبية', '+966509876543', 'contact@hayat-medical.com', 'السعودية', 'SAR'
WHERE NOT EXISTS (SELECT 1 FROM supplier WHERE supplier_name = 'شركة الحياة الطبية');


-- ─── 3. Users ───────────────────────────────────────────────

INSERT INTO users (user_name, password_hash, full_name, email, phone)
VALUES
    ('warehouse_clerk',   '$2a$10$dummyhashclerk000000000000000000000000000000000', 'أمين المستودع', 'wh.clerk@erp.local',   '+966500000001'),
    ('warehouse_manager', '$2a$10$dummyhashmgr00000000000000000000000000000000000', 'مدير المستودع', 'wh.manager@erp.local', '+966500000002')
ON CONFLICT (user_name) DO NOTHING;


-- ─── 4. Products (skip if name already exists) ──────────────

INSERT INTO products (name, barcode, sku, scientific_name, description, cost, selling_price, is_drug, controlled_substance)
SELECT 'Paracetamol 500mg', '6281001000001', 'MED-001', 'Acetaminophen', 'مسكن ألم وخافض حرارة', 5, 10, true, false
WHERE NOT EXISTS (SELECT 1 FROM products WHERE name = 'Paracetamol 500mg');

INSERT INTO products (name, barcode, sku, scientific_name, description, cost, selling_price, is_drug, controlled_substance)
SELECT 'Amoxicillin 250mg', '6281001000002', 'MED-002', 'Amoxicillin', 'مضاد حيوي واسع الطيف', 15, 30, true, false
WHERE NOT EXISTS (SELECT 1 FROM products WHERE name = 'Amoxicillin 250mg');

INSERT INTO products (name, barcode, sku, scientific_name, description, cost, selling_price, is_drug, controlled_substance)
SELECT 'Vitamin C 1000mg', '6281001000003', 'SUP-001', 'Ascorbic Acid', 'فيتامين ج - مكمل غذائي', 8, 20, false, false
WHERE NOT EXISTS (SELECT 1 FROM products WHERE name = 'Vitamin C 1000mg');

INSERT INTO products (name, barcode, sku, scientific_name, description, cost, selling_price, is_drug, controlled_substance)
SELECT 'Insulin Regular', '6281001000004', 'MED-003', 'Insulin Human', 'أنسولين منتظم للحقن', 100, 200, true, true
WHERE NOT EXISTS (SELECT 1 FROM products WHERE name = 'Insulin Regular');

INSERT INTO products (name, barcode, sku, scientific_name, description, cost, selling_price, is_drug, controlled_substance)
SELECT 'Cough Syrup', '6281001000005', 'MED-004', 'Dextromethorphan', 'شراب مهدئ للسعال', 25, 50, true, false
WHERE NOT EXISTS (SELECT 1 FROM products WHERE name = 'Cough Syrup');


-- ─── 5. Purchase Orders ─────────────────────────────────────
-- DB enum: APPROVED → Java APPROVED  |  CLOSED → Java COMPLETED
-- Both are receivable in the warehouse module.

-- PO 1: APPROVED (supplier = شركة النور)
INSERT INTO purchase_order (po_number, order_date, expected_date, supplier_id, requested_by, status, total_amount)
SELECT
    'PO-MOCK-001',
    CURRENT_DATE - INTERVAL '10 days',
    CURRENT_DATE + INTERVAL '5 days',
    (SELECT supplier_id FROM supplier WHERE supplier_name = 'شركة النور للأدوية' LIMIT 1)::integer,
    (SELECT user_id FROM users WHERE user_name = 'warehouse_manager' LIMIT 1)::integer,
    CAST('APPROVED' AS generic_status_t),
    1250
WHERE NOT EXISTS (SELECT 1 FROM purchase_order WHERE po_number = 'PO-MOCK-001');

-- PO 2: CLOSED / COMPLETED (supplier = شركة الحياة)
INSERT INTO purchase_order (po_number, order_date, expected_date, supplier_id, requested_by, status, total_amount)
SELECT
    'PO-MOCK-002',
    CURRENT_DATE - INTERVAL '15 days',
    CURRENT_DATE - INTERVAL '2 days',
    (SELECT supplier_id FROM supplier WHERE supplier_name = 'شركة الحياة الطبية' LIMIT 1)::integer,
    (SELECT user_id FROM users WHERE user_name = 'warehouse_manager' LIMIT 1)::integer,
    CAST('CLOSED' AS generic_status_t),
    4600
WHERE NOT EXISTS (SELECT 1 FROM purchase_order WHERE po_number = 'PO-MOCK-002');


-- ─── 6. Purchase Order Items ────────────────────────────────
-- Only insert if the PO exists and has no items yet.

-- NOTE: Hibernate maps PurchaseOrderItem to lowercase `po_items` table
-- (not the quoted "PO_items" created by legacy DDL).

-- PO-MOCK-001 items: Paracetamol 100 units + Amoxicillin 50 units
INSERT INTO po_items (po_id, prod_id, unit_price, qty_orderd, discount)
SELECT
    (SELECT po_id FROM purchase_order WHERE po_number = 'PO-MOCK-001'),
    (SELECT product_id FROM products WHERE name = 'Paracetamol 500mg' LIMIT 1),
    5,
    100,
    0
WHERE EXISTS (SELECT 1 FROM purchase_order WHERE po_number = 'PO-MOCK-001')
  AND NOT EXISTS (
      SELECT 1 FROM po_items
      WHERE po_id = (SELECT po_id FROM purchase_order WHERE po_number = 'PO-MOCK-001')
        AND prod_id = (SELECT product_id FROM products WHERE name = 'Paracetamol 500mg' LIMIT 1)
  );

INSERT INTO po_items (po_id, prod_id, unit_price, qty_orderd, discount)
SELECT
    (SELECT po_id FROM purchase_order WHERE po_number = 'PO-MOCK-001'),
    (SELECT product_id FROM products WHERE name = 'Amoxicillin 250mg' LIMIT 1),
    15,
    50,
    0
WHERE EXISTS (SELECT 1 FROM purchase_order WHERE po_number = 'PO-MOCK-001')
  AND NOT EXISTS (
      SELECT 1 FROM po_items
      WHERE po_id = (SELECT po_id FROM purchase_order WHERE po_number = 'PO-MOCK-001')
        AND prod_id = (SELECT product_id FROM products WHERE name = 'Amoxicillin 250mg' LIMIT 1)
  );

-- PO-MOCK-002 items: Vitamin C 200 units + Insulin 30 units
INSERT INTO po_items (po_id, prod_id, unit_price, qty_orderd, discount)
SELECT
    (SELECT po_id FROM purchase_order WHERE po_number = 'PO-MOCK-002'),
    (SELECT product_id FROM products WHERE name = 'Vitamin C 1000mg' LIMIT 1),
    8,
    200,
    0
WHERE EXISTS (SELECT 1 FROM purchase_order WHERE po_number = 'PO-MOCK-002')
  AND NOT EXISTS (
      SELECT 1 FROM po_items
      WHERE po_id = (SELECT po_id FROM purchase_order WHERE po_number = 'PO-MOCK-002')
        AND prod_id = (SELECT product_id FROM products WHERE name = 'Vitamin C 1000mg' LIMIT 1)
  );

INSERT INTO po_items (po_id, prod_id, unit_price, qty_orderd, discount)
SELECT
    (SELECT po_id FROM purchase_order WHERE po_number = 'PO-MOCK-002'),
    (SELECT product_id FROM products WHERE name = 'Insulin Regular' LIMIT 1),
    100,
    30,
    0
WHERE EXISTS (SELECT 1 FROM purchase_order WHERE po_number = 'PO-MOCK-002')
  AND NOT EXISTS (
      SELECT 1 FROM po_items
      WHERE po_id = (SELECT po_id FROM purchase_order WHERE po_number = 'PO-MOCK-002')
        AND prod_id = (SELECT product_id FROM products WHERE name = 'Insulin Regular' LIMIT 1)
  );


-- ─── 7. Reorder Levels ─────────────────────────────────────

INSERT INTO reorder_level (product_id, reorder_threshold)
SELECT product_id, 50
FROM products WHERE name = 'Paracetamol 500mg'
ON CONFLICT (product_id) DO NOTHING;

INSERT INTO reorder_level (product_id, reorder_threshold)
SELECT product_id, 30
FROM products WHERE name = 'Amoxicillin 250mg'
ON CONFLICT (product_id) DO NOTHING;

INSERT INTO reorder_level (product_id, reorder_threshold)
SELECT product_id, 100
FROM products WHERE name = 'Vitamin C 1000mg'
ON CONFLICT (product_id) DO NOTHING;

INSERT INTO reorder_level (product_id, reorder_threshold)
SELECT product_id, 20
FROM products WHERE name = 'Insulin Regular'
ON CONFLICT (product_id) DO NOTHING;

INSERT INTO reorder_level (product_id, reorder_threshold)
SELECT product_id, 40
FROM products WHERE name = 'Cough Syrup'
ON CONFLICT (product_id) DO NOTHING;
