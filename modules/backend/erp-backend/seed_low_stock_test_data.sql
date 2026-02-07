-- =====================================================
-- Low Stock Test Data Seeder
-- =====================================================
-- This script creates test data for the Low Stock Alerts page.
-- It sets some products to have low stock (below threshold).
-- 
-- Default threshold is 10 (from LowStockService).
-- 
-- Running this script is IDEMPOTENT - safe to run multiple times.
-- 
-- INCLUDES: 4 products from Supplier PDF for RFQ testing:
--   PAR-LOW-001, AMO-250-010, VIT-C-1000, INS-GLA-3ML
-- =====================================================

BEGIN;

-- =====================================================
-- 1. Ensure base data exists (products, locations)
-- =====================================================

-- Insert test location if not exists (using lowercase enum values)
INSERT INTO location (location_id, location_name, location_type, address, status, is_direct_to_main)
VALUES (1, 'Main Warehouse', 'warehouse', '123 Main Street, Cairo', 'ACTIVE', true)
ON CONFLICT (location_id) DO UPDATE SET 
    location_name = EXCLUDED.location_name,
    status = 'ACTIVE';

-- Insert another branch for multi-location testing
INSERT INTO location (location_id, location_name, location_type, address, status, is_direct_to_main)
VALUES (2, 'Downtown Pharmacy', 'branch', '456 Downtown Ave, Cairo', 'ACTIVE', false)
ON CONFLICT (location_id) DO UPDATE SET 
    location_name = EXCLUDED.location_name,
    status = 'ACTIVE';

-- Reset location sequence
SELECT setval('location_location_id_seq', GREATEST((SELECT COALESCE(MAX(location_id), 0) FROM location), 2), true);

-- =====================================================
-- 2. Insert/Update test products for low stock testing
-- =====================================================

-- ========== SUPPLIER PDF PRODUCTS (4 products matching PDF test data) ==========
-- These products match the SKUs used in supplier PDF responses for RFQ testing

-- Product 201: PAR-LOW-001 — Paracetamol 500mg Tablets (OUT OF STOCK)
INSERT INTO products (product_id, name, barcode, sku, scientific_name, description, cost, selling_price, is_drug, controlled_substance, safety_stock_min, reorder_quantity)
VALUES (201, 'Paracetamol 500mg Tablets', 'PDF-PAR-001', 'PAR-LOW-001', 'Paracetamol', 'Pain reliever and fever reducer - 30 tablets per box', 350, 750, true, false, 20, 50)
ON CONFLICT (product_id) DO UPDATE SET 
    name = EXCLUDED.name,
    sku = EXCLUDED.sku,
    safety_stock_min = EXCLUDED.safety_stock_min,
    reorder_quantity = EXCLUDED.reorder_quantity;

-- Product 202: AMO-250-010 — Amoxicillin 250mg Capsules (VERY LOW STOCK)
INSERT INTO products (product_id, name, barcode, sku, scientific_name, description, cost, selling_price, is_drug, controlled_substance, safety_stock_min, reorder_quantity)
VALUES (202, 'Amoxicillin 250mg Capsules', 'PDF-AMO-002', 'AMO-250-010', 'Amoxicillin', 'Broad-spectrum antibiotic - 21 capsules per box', 1200, 2200, true, false, 20, 40)
ON CONFLICT (product_id) DO UPDATE SET 
    name = EXCLUDED.name,
    sku = EXCLUDED.sku,
    safety_stock_min = EXCLUDED.safety_stock_min,
    reorder_quantity = EXCLUDED.reorder_quantity;

-- Product 203: VIT-C-1000 — Vitamin C 1000mg (20 tabs) (LOW STOCK)
INSERT INTO products (product_id, name, barcode, sku, scientific_name, description, cost, selling_price, is_drug, controlled_substance, safety_stock_min, reorder_quantity)
VALUES (203, 'Vitamin C 1000mg (20 tabs)', 'PDF-VIT-003', 'VIT-C-1000', 'Ascorbic Acid', 'Immune support supplement - 20 effervescent tablets', 600, 1400, false, false, 20, 30)
ON CONFLICT (product_id) DO UPDATE SET 
    name = EXCLUDED.name,
    sku = EXCLUDED.sku,
    safety_stock_min = EXCLUDED.safety_stock_min,
    reorder_quantity = EXCLUDED.reorder_quantity;

-- Product 204: INS-GLA-3ML — Insulin Glargine 3ml Pen (LOW STOCK)
INSERT INTO products (product_id, name, barcode, sku, scientific_name, description, cost, selling_price, is_drug, controlled_substance, safety_stock_min, reorder_quantity)
VALUES (204, 'Insulin Glargine 3ml Pen', 'PDF-INS-004', 'INS-GLA-3ML', 'Insulin Glargine', 'Long-acting insulin for diabetes management - 5 pens per pack', 8500, 12000, true, true, 20, 25)
ON CONFLICT (product_id) DO UPDATE SET 
    name = EXCLUDED.name,
    sku = EXCLUDED.sku,
    safety_stock_min = EXCLUDED.safety_stock_min,
    reorder_quantity = EXCLUDED.reorder_quantity;

-- ========== ADDITIONAL LOW STOCK PRODUCTS (7 products) ==========

-- Product 101: Out of Stock (Paracetamol Arabic - critical)
INSERT INTO products (product_id, name, barcode, sku, scientific_name, description, cost, selling_price, is_drug, controlled_substance, safety_stock_min)
VALUES (101, 'باراسيتامول 500 ملغ', 'LOW001', 'PAR-500-AR', 'Paracetamol', 'مسكن للألم وخافض للحرارة - نفاد المخزون', 500, 1000, true, false, 20)
ON CONFLICT (product_id) DO UPDATE SET 
    name = EXCLUDED.name,
    sku = EXCLUDED.sku,
    safety_stock_min = EXCLUDED.safety_stock_min;

-- Product 102: Out of Stock (Amoxicillin Arabic - critical)
INSERT INTO products (product_id, name, barcode, sku, scientific_name, description, cost, selling_price, is_drug, controlled_substance, safety_stock_min)
VALUES (102, 'أموكسيسيلين 500 ملغ', 'LOW002', 'AMX-500-AR', 'Amoxicillin', 'مضاد حيوي واسع الطيف - نفاد المخزون', 1500, 2500, true, false, 20)
ON CONFLICT (product_id) DO UPDATE SET 
    name = EXCLUDED.name,
    sku = EXCLUDED.sku,
    safety_stock_min = EXCLUDED.safety_stock_min;

-- Product 103: Very Low Stock (Ibuprofen - 3 units)
INSERT INTO products (product_id, name, barcode, sku, scientific_name, description, cost, selling_price, is_drug, controlled_substance, safety_stock_min)
VALUES (103, 'إيبوبروفين 400 ملغ', 'LOW003', 'IBU-LOW-003', 'Ibuprofen', 'مسكن ومضاد للالتهابات', 800, 1500, true, false, 20)
ON CONFLICT (product_id) DO UPDATE SET 
    name = EXCLUDED.name,
    sku = EXCLUDED.sku,
    safety_stock_min = EXCLUDED.safety_stock_min;

-- Product 104: Low Stock (Vitamin D3 - 5 units)
INSERT INTO products (product_id, name, barcode, sku, scientific_name, description, cost, selling_price, is_drug, controlled_substance, safety_stock_min)
VALUES (104, 'فيتامين د3 1000 وحدة', 'LOW004', 'VIT-D3-LOW', 'Cholecalciferol', 'مكمل فيتامين د', 1200, 2500, false, false, 20)
ON CONFLICT (product_id) DO UPDATE SET 
    name = EXCLUDED.name,
    sku = EXCLUDED.sku,
    safety_stock_min = EXCLUDED.safety_stock_min;

-- Product 105: Low Stock (Omeprazole - 7 units)
INSERT INTO products (product_id, name, barcode, sku, scientific_name, description, cost, selling_price, is_drug, controlled_substance, safety_stock_min)
VALUES (105, 'أوميبرازول 20 ملغ', 'LOW005', 'OME-LOW-005', 'Omeprazole', 'مثبط مضخة البروتون للمعدة', 1500, 3000, true, false, 20)
ON CONFLICT (product_id) DO UPDATE SET 
    name = EXCLUDED.name,
    sku = EXCLUDED.sku,
    safety_stock_min = EXCLUDED.safety_stock_min;

-- Product 106: Low Stock (Metformin - 2 units)
INSERT INTO products (product_id, name, barcode, sku, scientific_name, description, cost, selling_price, is_drug, controlled_substance, safety_stock_min)
VALUES (106, 'ميتفورمين 500 ملغ', 'LOW006', 'MET-LOW-006', 'Metformin', 'دواء السكري', 1000, 2000, true, false, 20)
ON CONFLICT (product_id) DO UPDATE SET 
    name = EXCLUDED.name,
    sku = EXCLUDED.sku,
    safety_stock_min = EXCLUDED.safety_stock_min;

-- Product 107: Low Stock (Aspirin - 8 units)
INSERT INTO products (product_id, name, barcode, sku, scientific_name, description, cost, selling_price, is_drug, controlled_substance, safety_stock_min)
VALUES (107, 'أسبرين 100 ملغ', 'LOW007', 'ASP-LOW-007', 'Acetylsalicylic Acid', 'حماية القلب والأوعية الدموية', 300, 800, true, false, 20)
ON CONFLICT (product_id) DO UPDATE SET 
    name = EXCLUDED.name,
    sku = EXCLUDED.sku,
    safety_stock_min = EXCLUDED.safety_stock_min;

-- ========== NORMAL STOCK PRODUCTS (4 products with stock >= threshold) ==========

-- Product 108: Normal Stock (Vitamin C - 50 units)
INSERT INTO products (product_id, name, barcode, sku, scientific_name, description, cost, selling_price, is_drug, controlled_substance, safety_stock_min)
VALUES (108, 'فيتامين ج 1000 ملغ', 'NRM008', 'VIT-C-NRM', 'Ascorbic Acid', 'دعم جهاز المناعة', 800, 1800, false, false, 20)
ON CONFLICT (product_id) DO UPDATE SET 
    name = EXCLUDED.name,
    sku = EXCLUDED.sku,
    safety_stock_min = EXCLUDED.safety_stock_min;

-- Product 109: Normal Stock (Bandages - 100 units)
INSERT INTO products (product_id, name, barcode, sku, scientific_name, description, cost, selling_price, is_drug, controlled_substance, safety_stock_min)
VALUES (109, 'ضمادات طبية', 'NRM009', 'BAN-NRM-009', 'Bandages', 'ضمادات متنوعة للإسعافات الأولية', 500, 1200, false, false, 20)
ON CONFLICT (product_id) DO UPDATE SET 
    name = EXCLUDED.name,
    sku = EXCLUDED.sku,
    safety_stock_min = EXCLUDED.safety_stock_min;

-- Product 110: Normal Stock (Thermometer - 25 units)
INSERT INTO products (product_id, name, barcode, sku, scientific_name, description, cost, selling_price, is_drug, controlled_substance, safety_stock_min)
VALUES (110, 'ميزان حرارة رقمي', 'NRM010', 'THM-NRM-010', 'Digital Thermometer', 'ميزان حرارة رقمي للجسم', 1500, 3000, false, false, 20)
ON CONFLICT (product_id) DO UPDATE SET 
    name = EXCLUDED.name,
    sku = EXCLUDED.sku,
    safety_stock_min = EXCLUDED.safety_stock_min;

-- Product 111: Normal Stock (Multivitamin - 200 units)
INSERT INTO products (product_id, name, barcode, sku, scientific_name, description, cost, selling_price, is_drug, controlled_substance, safety_stock_min)
VALUES (111, 'فيتامينات متعددة', 'NRM011', 'VIT-NRM-011', 'Multivitamin', 'مكمل غذائي شامل', 2500, 4500, false, false, 20)
ON CONFLICT (product_id) DO UPDATE SET 
    name = EXCLUDED.name,
    sku = EXCLUDED.sku,
    safety_stock_min = EXCLUDED.safety_stock_min;

-- Reset products sequence (now includes 201-204)
SELECT setval('products_product_id_seq', GREATEST((SELECT COALESCE(MAX(product_id), 0) FROM products), 204), true);

-- =====================================================
-- 3. Insert test categories and link products
-- =====================================================

-- Insert categories if not exist
INSERT INTO categories (cat_id, name, description)
VALUES 
    (1, 'مسكنات', 'أدوية تسكين الألم'),
    (2, 'مضادات حيوية', 'أدوية مضادة للبكتيريا'),
    (3, 'فيتامينات', 'مكملات غذائية'),
    (4, 'أدوية المعدة', 'أدوية الجهاز الهضمي'),
    (5, 'أدوية السكري', 'أدوية مرض السكري'),
    (6, 'أدوية القلب', 'أدوية القلب والأوعية'),
    (7, 'إسعافات أولية', 'مستلزمات الإسعافات الأولية')
ON CONFLICT (cat_id) DO UPDATE SET name = EXCLUDED.name;

SELECT setval('categories_cat_id_seq', GREATEST((SELECT COALESCE(MAX(cat_id), 0) FROM categories), 7), true);

-- Link products to categories
INSERT INTO product_category (product_id, category_id)
VALUES 
    (101, 1), -- Paracetamol -> Pain Relief
    (102, 2), -- Amoxicillin -> Antibiotics
    (103, 1), -- Ibuprofen -> Pain Relief
    (104, 3), -- Vitamin D3 -> Vitamins
    (105, 4), -- Omeprazole -> Digestive
    (106, 5), -- Metformin -> Diabetes
    (107, 6), -- Aspirin -> Cardiovascular
    (108, 3), -- Vitamin C -> Vitamins
    (109, 7), -- Bandages -> First Aid
    (110, 7), -- Thermometer -> First Aid
    (111, 3)  -- Multivitamin -> Vitamins
ON CONFLICT (product_id, category_id) DO NOTHING;

-- =====================================================
-- 4. Set stock levels (THE CRITICAL PART)
-- =====================================================

-- Delete existing stock levels for our test products to ensure clean state
DELETE FROM location_stock_level WHERE product_id IN (101, 102, 103, 104, 105, 106, 107, 108, 109, 110, 111, 201, 202, 203, 204);

-- ========== PDF PRODUCTS - LOW STOCK (for RFQ/PDF testing) ==========
-- Threshold is 20 (set via safety_stock_min), so these are all below threshold
INSERT INTO location_stock_level (product_id, location_id, stock_type, on_hand_quantity, dispatch_method)
VALUES 
    -- OUT OF STOCK (0 units) - PAR-LOW-001
    (201, 1, 'available', 0, 'FIFO'),   -- Paracetamol 500mg Tablets: 0 units (CRITICAL)
    
    -- VERY LOW STOCK (1-5 units) - AMO-250-010, VIT-C-1000
    (202, 1, 'available', 3, 'FIFO'),   -- Amoxicillin 250mg Capsules: 3 units
    (203, 1, 'available', 5, 'FIFO'),   -- Vitamin C 1000mg (20 tabs): 5 units
    
    -- LOW STOCK (6-15 units) - INS-GLA-3ML
    (204, 1, 'available', 8, 'FIFO');   -- Insulin Glargine 3ml Pen: 8 units

-- ========== ADDITIONAL LOW STOCK PRODUCTS ==========
INSERT INTO location_stock_level (product_id, location_id, stock_type, on_hand_quantity, dispatch_method)
VALUES 
    -- OUT OF STOCK (0 units)
    (101, 1, 'available', 0, 'FIFO'),   -- باراسيتامول: 0 units (CRITICAL)
    (102, 1, 'available', 0, 'FIFO'),   -- أموكسيسيلين: 0 units (CRITICAL)
    
    -- VERY LOW STOCK (1-5 units)
    (103, 1, 'available', 3, 'FIFO'),   -- إيبوبروفين: 3 units
    (104, 1, 'available', 5, 'FIFO'),   -- فيتامين د3: 5 units
    (106, 1, 'available', 2, 'FIFO'),   -- ميتفورمين: 2 units
    
    -- LOW STOCK (6-15 units)
    (105, 1, 'available', 7, 'FIFO'),   -- أوميبرازول: 7 units
    (107, 1, 'available', 8, 'FIFO');   -- أسبرين: 8 units

-- Insert NORMAL STOCK levels (Main Warehouse - location_id = 1)
INSERT INTO location_stock_level (product_id, location_id, stock_type, on_hand_quantity, dispatch_method)
VALUES 
    (108, 1, 'available', 50, 'FIFO'),  -- فيتامين ج: 50 units (normal)
    (109, 1, 'available', 100, 'FIFO'), -- ضمادات: 100 units (normal)
    (110, 1, 'available', 25, 'FIFO'),  -- ميزان حرارة: 25 units (normal)
    (111, 1, 'available', 200, 'FIFO'); -- فيتامينات متعددة: 200 units (normal)

-- Also add some low stock at Downtown Pharmacy (location_id = 2) for multi-location testing
INSERT INTO location_stock_level (product_id, location_id, stock_type, on_hand_quantity, dispatch_method)
VALUES 
    (201, 2, 'available', 2, 'FIFO'),   -- PAR-LOW-001 at Downtown: 2 units (low)
    (202, 2, 'available', 0, 'FIFO'),   -- AMO-250-010 at Downtown: 0 units (out of stock)
    (101, 2, 'available', 0, 'FIFO'),   -- باراسيتامول at Downtown: 0 units
    (103, 2, 'available', 1, 'FIFO'),   -- إيبوبروفين at Downtown: 1 unit
    (108, 2, 'available', 30, 'FIFO');  -- فيتامين ج at Downtown: 30 units (normal)

-- =====================================================
-- 5. Supplier linking (SKIPPED - requires Products table sync)
-- =====================================================
-- Note: Supplier_Product references "Products" (uppercase) table
-- which is separate from "products" (lowercase) used by JPA.
-- Supplier display in Low Stock Alerts will show 'N/A' for these test products.

COMMIT;

-- =====================================================
-- 6. Verification - Show what was created
-- =====================================================

SELECT '========================================' as separator;
SELECT 'LOW STOCK TEST DATA SEEDED SUCCESSFULLY' as status;
SELECT '========================================' as separator;

SELECT 
    '--- LOW STOCK PRODUCTS (will appear in alerts) ---' as info;

SELECT 
    p.product_id,
    p.name as product_name,
    p.sku,
    l.location_name,
    sl.on_hand_quantity as current_stock,
    COALESCE(p.safety_stock_min, 10) as threshold,
    CASE 
        WHEN sl.on_hand_quantity = 0 THEN 'نفاد كامل (CRITICAL)'
        WHEN sl.on_hand_quantity < 5 THEN 'منخفض جداً (VERY LOW)'
        ELSE 'منخفض (LOW)'
    END as status
FROM products p
JOIN location_stock_level sl ON p.product_id = sl.product_id
JOIN location l ON sl.location_id = l.location_id
WHERE sl.on_hand_quantity < COALESCE(p.safety_stock_min, 10)
ORDER BY sl.on_hand_quantity ASC, p.product_id;

SELECT 
    '--- SUPPLIER PDF PRODUCTS (low stock for RFQ testing) ---' as info;

SELECT 
    p.product_id,
    p.name as product_name,
    p.sku,
    l.location_name,
    sl.on_hand_quantity as current_stock,
    COALESCE(p.safety_stock_min, 20) as threshold,
    CASE 
        WHEN sl.on_hand_quantity = 0 THEN 'نفاد كامل (OUT OF STOCK)'
        WHEN sl.on_hand_quantity < 5 THEN 'منخفض جداً (VERY LOW)'
        ELSE 'منخفض (LOW)'
    END as status
FROM products p
JOIN location_stock_level sl ON p.product_id = sl.product_id
JOIN location l ON sl.location_id = l.location_id
WHERE p.product_id IN (201, 202, 203, 204)
ORDER BY sl.on_hand_quantity ASC, p.product_id;

SELECT 
    '--- NORMAL STOCK PRODUCTS (for comparison) ---' as info;

SELECT 
    p.product_id,
    p.name as product_name,
    p.sku,
    l.location_name,
    sl.on_hand_quantity as current_stock,
    COALESCE(p.safety_stock_min, 20) as threshold,
    'طبيعي (NORMAL)' as status
FROM products p
JOIN location_stock_level sl ON p.product_id = sl.product_id
JOIN location l ON sl.location_id = l.location_id
WHERE sl.on_hand_quantity >= 20
AND p.product_id IN (108, 109, 110, 111)
ORDER BY p.product_id;

SELECT 
    '========================================' as separator;
SELECT 
    'Total Low Stock Items (stock < threshold): ' || COUNT(*) as summary
FROM products p
JOIN location_stock_level sl ON p.product_id = sl.product_id
WHERE sl.on_hand_quantity < COALESCE(p.safety_stock_min, 20);

