-- Insert sample inventory data
-- This script inserts sample data for products, categories, locations, etc.

-- First, insert measurement units if they don't exist
INSERT INTO measurement_units (name, is_base_unit, con_fact, description, sympol)
VALUES 
    ('Milligram', true, 1, 'Base unit for weight', 'mg'),
    ('Gram', false, 1000, '1000 milligrams', 'g'),
    ('Tablet', true, 1, 'Base unit for tablets', 'tab'),
    ('Capsule', true, 1, 'Base unit for capsules', 'cap'),
    ('Milliliter', true, 1, 'Base unit for volume', 'ml'),
    ('Liter', false, 1000, '1000 milliliters', 'L')
ON CONFLICT DO NOTHING;

-- Insert categories
INSERT INTO categories (name, description)
VALUES 
    ('Antibiotics', 'Medications that fight bacterial infections'),
    ('Pain Relief', 'Analgesics and pain management medications'),
    ('Cardiovascular', 'Heart and blood pressure medications'),
    ('Vitamins', 'Dietary supplements and vitamins'),
    ('Respiratory', 'Medications for respiratory conditions')
ON CONFLICT DO NOTHING;

-- Insert locations
INSERT INTO location (location_name, location_type, status, address, is_direct_to_main)
VALUES 
    ('Main Warehouse', 'WAREHOUSE', 'ACTIVE', '123 Main Street', true),
    ('Pharmacy Store 1', 'PHARMACY', 'ACTIVE', '456 Pharmacy Ave', false),
    ('Branch Store 2', 'BRANCH', 'ACTIVE', '789 Branch Road', false)
ON CONFLICT DO NOTHING;

-- Insert products
INSERT INTO products (
    name, 
    sku,
    barcode,
    scientific_name,
    description,
    cost,
    selling_price,
    is_drug,
    controlled_substance,
    measurement_unit_id
)
SELECT 
    'Amoxicillin 500mg',
    'AMX-500',
    '1234567890123',
    'Amoxicillin',
    'Broad-spectrum antibiotic for bacterial infections',
    250,  -- cost in cents (2.50)
    499,  -- selling price in cents (4.99)
    true,
    false,
    (SELECT m_id FROM measurement_units WHERE sympol = 'cap' LIMIT 1)
WHERE NOT EXISTS (SELECT 1 FROM products WHERE sku = 'AMX-500');

INSERT INTO products (
    name, 
    sku,
    barcode,
    scientific_name,
    description,
    cost,
    selling_price,
    is_drug,
    controlled_substance,
    measurement_unit_id
)
SELECT 
    'Paracetamol 500mg',
    'PAR-500',
    '2345678901234',
    'Paracetamol',
    'Pain reliever and fever reducer',
    50,   -- cost in cents (0.50)
    120,  -- selling price in cents (1.20)
    true,
    false,
    (SELECT m_id FROM measurement_units WHERE sympol = 'tab' LIMIT 1)
WHERE NOT EXISTS (SELECT 1 FROM products WHERE sku = 'PAR-500');

INSERT INTO products (
    name, 
    sku,
    barcode,
    scientific_name,
    description,
    cost,
    selling_price,
    is_drug,
    controlled_substance,
    measurement_unit_id
)
SELECT 
    'Vitamin C 1000mg',
    'VIT-C-1000',
    '3456789012345',
    'Ascorbic Acid',
    'Immune system support and antioxidant',
    120,  -- cost in cents (1.20)
    350,  -- selling price in cents (3.50)
    false,
    false,
    (SELECT m_id FROM measurement_units WHERE sympol = 'tab' LIMIT 1)
WHERE NOT EXISTS (SELECT 1 FROM products WHERE sku = 'VIT-C-1000');

-- Link products to categories
INSERT INTO product_category (product_id, category_id)
SELECT 
    (SELECT product_id FROM products WHERE sku = 'AMX-500' LIMIT 1),
    (SELECT cat_id FROM categories WHERE name = 'Antibiotics' LIMIT 1)
ON CONFLICT DO NOTHING;

INSERT INTO product_category (product_id, category_id)
SELECT 
    (SELECT product_id FROM products WHERE sku = 'PAR-500' LIMIT 1),
    (SELECT cat_id FROM categories WHERE name = 'Pain Relief' LIMIT 1)
ON CONFLICT DO NOTHING;

INSERT INTO product_category (product_id, category_id)
SELECT 
    (SELECT product_id FROM products WHERE sku = 'VIT-C-1000' LIMIT 1),
    (SELECT cat_id FROM categories WHERE name = 'Vitamins' LIMIT 1)
ON CONFLICT DO NOTHING;

-- Insert sample batches
INSERT INTO batches (
    product_id,
    location_id,
    stock_type,
    quantity,
    batch_number,
    cost,
    manufacturing_date,
    expiry_date,
    receiving_date
)
SELECT 
    (SELECT product_id FROM products WHERE sku = 'AMX-500' LIMIT 1),
    (SELECT location_id FROM location WHERE location_name = 'Main Warehouse' LIMIT 1),
    'AVAILABLE',
    500,
    'BAT-AMX-001',
    250,
    CURRENT_DATE - INTERVAL '6 months',
    CURRENT_DATE + INTERVAL '18 months',
    CURRENT_DATE - INTERVAL '5 months'
WHERE NOT EXISTS (SELECT 1 FROM batches WHERE batch_number = 'BAT-AMX-001');

INSERT INTO batches (
    product_id,
    location_id,
    stock_type,
    quantity,
    batch_number,
    cost,
    manufacturing_date,
    expiry_date,
    receiving_date
)
SELECT 
    (SELECT product_id FROM products WHERE sku = 'PAR-500' LIMIT 1),
    (SELECT location_id FROM location WHERE location_name = 'Main Warehouse' LIMIT 1),
    'AVAILABLE',
    1000,
    'BAT-PAR-001',
    50,
    CURRENT_DATE - INTERVAL '3 months',
    CURRENT_DATE + INTERVAL '21 months',
    CURRENT_DATE - INTERVAL '2 months'
WHERE NOT EXISTS (SELECT 1 FROM batches WHERE batch_number = 'BAT-PAR-001');

-- Insert stock levels
INSERT INTO location_stock_level (product_id, location_id, stock_type, on_hand_quantity, dispatch_method)
SELECT 
    (SELECT product_id FROM products WHERE sku = 'AMX-500' LIMIT 1),
    (SELECT location_id FROM location WHERE location_name = 'Main Warehouse' LIMIT 1),
    'AVAILABLE',
    500,
    'FIFO'
ON CONFLICT DO NOTHING;

INSERT INTO location_stock_level (product_id, location_id, stock_type, on_hand_quantity, dispatch_method)
SELECT 
    (SELECT product_id FROM products WHERE sku = 'PAR-500' LIMIT 1),
    (SELECT location_id FROM location WHERE location_name = 'Main Warehouse' LIMIT 1),
    'AVAILABLE',
    1000,
    'FIFO'
ON CONFLICT DO NOTHING;

-- Success message
DO $$
DECLARE
    product_count INTEGER;
    category_count INTEGER;
    location_count INTEGER;
    batch_count INTEGER;
BEGIN
    SELECT COUNT(*) INTO product_count FROM products;
    SELECT COUNT(*) INTO category_count FROM categories;
    SELECT COUNT(*) INTO location_count FROM location;
    SELECT COUNT(*) INTO batch_count FROM batches;
    
    RAISE NOTICE '✅ Sample inventory data inserted successfully!';
    RAISE NOTICE '📦 Products: %', product_count;
    RAISE NOTICE '📁 Categories: %', category_count;
    RAISE NOTICE '📍 Locations: %', location_count;
    RAISE NOTICE '📊 Batches: %', batch_count;
END $$;

