-- Sample Data for Pharmacy ERP System
-- Run this after the schema is created

-- =====================================================
-- INVENTORY MODULE SAMPLE DATA
-- =====================================================

-- Sample Categories
INSERT INTO categories (cat_name, descr) VALUES
('Antibiotics', 'Medications that fight bacterial infections'),
('Pain Relief', 'Analgesics and pain management medications'),
('Cardiovascular', 'Heart and blood pressure medications'),
('Vitamins', 'Dietary supplements and vitamins'),
('Respiratory', 'Medications for respiratory conditions')
ON CONFLICT DO NOTHING;

-- Sample Measurement Units
INSERT INTO measurement_units (unit_name, abbreviation, base_unit, conversion_factor) VALUES
('Milligram', 'mg', 'mg', 1.0),
('Gram', 'g', 'mg', 1000.0),
('Milliliter', 'ml', 'ml', 1.0),
('Liter', 'L', 'ml', 1000.0),
('Tablet', 'tab', 'tab', 1.0),
('Capsule', 'cap', 'cap', 1.0),
('Piece', 'pcs', 'pcs', 1.0)
ON CONFLICT DO NOTHING;

-- Sample Products
INSERT INTO products (
    name, 
    sku,
    barcode,
    scientific_name,
    description,
    cost,
    selling_price,
    concentration,
    manufacturer,
    is_drug,
    controlled_substance,
    drug_type,
    storage_conditions,
    category_id,
    measurement_unit_id
) 
SELECT 
    'Amoxicillin 500mg',
    'AMX-500',
    '1234567890123',
    'Amoxicillin',
    'Broad-spectrum antibiotic for bacterial infections',
    2.50,
    4.99,
    '500mg',
    'PharmaCorp Inc.',
    true,
    false,
    'branded',
    'Store at room temperature (15-30°C)',
    (SELECT cat_id FROM categories WHERE cat_name = 'Antibiotics' LIMIT 1),
    (SELECT m_id FROM measurement_units WHERE abbreviation = 'cap' LIMIT 1)
WHERE NOT EXISTS (SELECT 1 FROM products WHERE sku = 'AMX-500');

INSERT INTO products (
    name, 
    sku,
    barcode,
    scientific_name,
    description,
    cost,
    selling_price,
    concentration,
    manufacturer,
    is_drug,
    controlled_substance,
    drug_type,
    storage_conditions,
    category_id,
    measurement_unit_id
) 
SELECT 
    'Paracetamol 500mg',
    'PAR-500',
    '2345678901234',
    'Paracetamol',
    'Pain reliever and fever reducer',
    0.50,
    1.20,
    '500mg',
    'MediPharm Ltd.',
    true,
    false,
    'generic',
    'Store in a cool, dry place',
    (SELECT cat_id FROM categories WHERE cat_name = 'Pain Relief' LIMIT 1),
    (SELECT m_id FROM measurement_units WHERE abbreviation = 'tab' LIMIT 1)
WHERE NOT EXISTS (SELECT 1 FROM products WHERE sku = 'PAR-500');

INSERT INTO products (
    name, 
    sku,
    barcode,
    scientific_name,
    description,
    cost,
    selling_price,
    concentration,
    manufacturer,
    is_drug,
    controlled_substance,
    drug_type,
    storage_conditions,
    category_id,
    measurement_unit_id
) 
SELECT 
    'Vitamin C 1000mg',
    'VIT-C-1000',
    '3456789012345',
    'Ascorbic Acid',
    'Immune system support and antioxidant',
    1.20,
    3.50,
    '1000mg',
    'HealthPlus Pharma',
    false,
    false,
    NULL,
    'Store in a cool, dry place away from light',
    (SELECT cat_id FROM categories WHERE cat_name = 'Vitamins' LIMIT 1),
    (SELECT m_id FROM measurement_units WHERE abbreviation = 'tab' LIMIT 1)
WHERE NOT EXISTS (SELECT 1 FROM products WHERE sku = 'VIT-C-1000');

INSERT INTO products (
    name, 
    sku,
    barcode,
    scientific_name,
    description,
    cost,
    selling_price,
    concentration,
    manufacturer,
    is_drug,
    controlled_substance,
    drug_type,
    storage_conditions,
    category_id,
    measurement_unit_id
) 
SELECT 
    'Ibuprofen 400mg',
    'IBU-400',
    '4567890123456',
    'Ibuprofen',
    'Non-steroidal anti-inflammatory drug (NSAID)',
    0.80,
    2.50,
    '400mg',
    'MediPharm Ltd.',
    true,
    false,
    'generic',
    'Store at room temperature',
    (SELECT cat_id FROM categories WHERE cat_name = 'Pain Relief' LIMIT 1),
    (SELECT m_id FROM measurement_units WHERE abbreviation = 'tab' LIMIT 1)
WHERE NOT EXISTS (SELECT 1 FROM products WHERE sku = 'IBU-400');

-- Sample Locations
INSERT INTO location (location_name, location_type, is_active)
SELECT 'Main Storage Room', 'STORAGE', true
WHERE NOT EXISTS (SELECT 1 FROM location WHERE location_name = 'Main Storage Room');

INSERT INTO location (location_name, location_type, is_active)
SELECT 'Cold Storage', 'STORAGE', true
WHERE NOT EXISTS (SELECT 1 FROM location WHERE location_name = 'Cold Storage');

INSERT INTO location (location_name, location_type, is_active)
SELECT 'Dispensary Counter', 'DISPENSING', true
WHERE NOT EXISTS (SELECT 1 FROM location WHERE location_name = 'Dispensary Counter');

-- =====================================================
-- PURCHASES MODULE SAMPLE DATA
-- =====================================================

-- Sample Suppliers (using proper enum values: 'active' or 'inactive')
INSERT INTO supplier (
    supplier_name,
    supplier_email,
    supplier_phone,
    country,
    rating,
    active_status,
    currency
)
SELECT 
    'PharmaCorp International',
    'contact@pharmacorp.com',
    '+1-555-0101',
    'United States',
    4.5,
    'active'::supplier_active_status_t,
    'USD'
WHERE NOT EXISTS (SELECT 1 FROM supplier WHERE supplier_email = 'contact@pharmacorp.com');

INSERT INTO supplier (
    supplier_name,
    supplier_email,
    supplier_phone,
    country,
    rating,
    active_status,
    currency
)
SELECT 
    'MediSupply Europe',
    'sales@medisupply.eu',
    '+44-20-1234-5678',
    'United Kingdom',
    4.8,
    'active'::supplier_active_status_t,
    'GBP'
WHERE NOT EXISTS (SELECT 1 FROM supplier WHERE supplier_email = 'sales@medisupply.eu');

INSERT INTO supplier (
    supplier_name,
    supplier_email,
    supplier_phone,
    country,
    rating,
    active_status,
    currency
)
SELECT 
    'Asian Pharmaceuticals Ltd',
    'info@asianpharma.in',
    '+91-22-9876-5432',
    'India',
    4.2,
    'active'::supplier_active_status_t,
    'INR'
WHERE NOT EXISTS (SELECT 1 FROM supplier WHERE supplier_email = 'info@asianpharma.in');

INSERT INTO supplier (
    supplier_name,
    supplier_email,
    supplier_phone,
    country,
    rating,
    active_status,
    currency
)
SELECT 
    'EuroPharma Solutions',
    'contact@europharma.de',
    '+49-30-1234-5678',
    'Germany',
    4.7,
    'active'::supplier_active_status_t,
    'EUR'
WHERE NOT EXISTS (SELECT 1 FROM supplier WHERE supplier_email = 'contact@europharma.de');

-- Sample Batches
INSERT INTO batches (
    batch_num,
    product_id,
    supplier_id,
    quantity_units,
    init_quantity_units,
    unit_cost,
    manufacturing_date,
    expiry_date,
    status
)
SELECT 
    'BAT-AMX-001',
    (SELECT product_id FROM products WHERE sku = 'AMX-500' LIMIT 1),
    (SELECT supplier_id FROM supplier WHERE supplier_name = 'PharmaCorp International' LIMIT 1),
    500,
    500,
    2.50,
    CURRENT_DATE - INTERVAL '6 months',
    CURRENT_DATE + INTERVAL '18 months',
    'available'
WHERE NOT EXISTS (SELECT 1 FROM batches WHERE batch_num = 'BAT-AMX-001');

INSERT INTO batches (
    batch_num,
    product_id,
    supplier_id,
    quantity_units,
    init_quantity_units,
    unit_cost,
    manufacturing_date,
    expiry_date,
    status
)
SELECT 
    'BAT-PAR-001',
    (SELECT product_id FROM products WHERE sku = 'PAR-500' LIMIT 1),
    (SELECT supplier_id FROM supplier WHERE supplier_name = 'MediSupply Europe' LIMIT 1),
    1000,
    1000,
    0.50,
    CURRENT_DATE - INTERVAL '3 months',
    CURRENT_DATE + INTERVAL '21 months',
    'available'
WHERE NOT EXISTS (SELECT 1 FROM batches WHERE batch_num = 'BAT-PAR-001');

INSERT INTO batches (
    batch_num,
    product_id,
    supplier_id,
    quantity_units,
    init_quantity_units,
    unit_cost,
    manufacturing_date,
    expiry_date,
    status
)
SELECT 
    'BAT-VIT-001',
    (SELECT product_id FROM products WHERE sku = 'VIT-C-1000' LIMIT 1),
    (SELECT supplier_id FROM supplier WHERE supplier_name = 'Asian Pharmaceuticals Ltd' LIMIT 1),
    750,
    750,
    1.20,
    CURRENT_DATE - INTERVAL '2 months',
    CURRENT_DATE + INTERVAL '22 months',
    'available'
WHERE NOT EXISTS (SELECT 1 FROM batches WHERE batch_num = 'BAT-VIT-001');

-- Sample Purchase Orders
INSERT INTO purchase_order (
    po_number,
    supplier_id,
    po_date,
    estimated_delivery_date,
    status,
    total_amount,
    currency
)
SELECT 
    'PO-2024-001',
    (SELECT supplier_id FROM supplier WHERE supplier_name = 'MediSupply Europe' LIMIT 1),
    CURRENT_DATE - INTERVAL '3 days',
    CURRENT_DATE + INTERVAL '12 days',
    'confirmed',
    8750.00,
    'GBP'
WHERE NOT EXISTS (SELECT 1 FROM purchase_order WHERE po_number = 'PO-2024-001');

INSERT INTO purchase_order (
    po_number,
    supplier_id,
    po_date,
    estimated_delivery_date,
    status,
    total_amount,
    currency
)
SELECT 
    'PO-2024-002',
    (SELECT supplier_id FROM supplier WHERE supplier_name = 'Asian Pharmaceuticals Ltd' LIMIT 1),
    CURRENT_DATE - INTERVAL '7 days',
    CURRENT_DATE + INTERVAL '8 days',
    'pending',
    15200.00,
    'INR'
WHERE NOT EXISTS (SELECT 1 FROM purchase_order WHERE po_number = 'PO-2024-002');

-- Success message
DO $$
DECLARE
    product_count INTEGER;
    supplier_count INTEGER;
    batch_count INTEGER;
BEGIN
    SELECT COUNT(*) INTO product_count FROM products;
    SELECT COUNT(*) INTO supplier_count FROM supplier;
    SELECT COUNT(*) INTO batch_count FROM batches;
    
    RAISE NOTICE '✅ Sample data inserted successfully!';
    RAISE NOTICE '📦 Products: %', product_count;
    RAISE NOTICE '🏢 Suppliers: %', supplier_count;
    RAISE NOTICE '📊 Batches: %', batch_count;
    RAISE NOTICE '';
    RAISE NOTICE '🚀 You can now test the system at http://localhost:5173';
END $$;


-- Sample Measurement Units
INSERT INTO measurement_unit (unit_name, abbreviation) VALUES
('Milligram', 'mg'),
('Gram', 'g'),
('Milliliter', 'ml'),
('Liter', 'L'),
('Tablet', 'tab'),
('Capsule', 'cap'),
('Piece', 'pcs')
ON CONFLICT DO NOTHING;

-- Sample Products
INSERT INTO product (
    product_name, 
    generic_name, 
    category_id,
    dosage_form,
    strength,
    unit_of_measure,
    manufacturer,
    requires_prescription,
    storage_conditions,
    description,
    status
) 
SELECT 
    'Amoxicillin 500mg',
    'Amoxicillin',
    (SELECT category_id FROM category WHERE category_name = 'Antibiotics' LIMIT 1),
    'Capsule',
    '500',
    'mg',
    'PharmaCorp Inc.',
    true,
    'Store at room temperature (15-30°C)',
    'Broad-spectrum antibiotic for bacterial infections',
    'ACTIVE'
WHERE NOT EXISTS (SELECT 1 FROM product WHERE product_name = 'Amoxicillin 500mg');

INSERT INTO product (
    product_name, 
    generic_name, 
    category_id,
    dosage_form,
    strength,
    unit_of_measure,
    manufacturer,
    requires_prescription,
    storage_conditions,
    description,
    status
) 
SELECT 
    'Paracetamol 500mg',
    'Paracetamol',
    (SELECT category_id FROM category WHERE category_name = 'Pain Relief' LIMIT 1),
    'Tablet',
    '500',
    'mg',
    'MediPharm Ltd.',
    false,
    'Store in a cool, dry place',
    'Pain reliever and fever reducer',
    'ACTIVE'
WHERE NOT EXISTS (SELECT 1 FROM product WHERE product_name = 'Paracetamol 500mg');

INSERT INTO product (
    product_name, 
    generic_name, 
    category_id,
    dosage_form,
    strength,
    unit_of_measure,
    manufacturer,
    requires_prescription,
    storage_conditions,
    description,
    status
) 
SELECT 
    'Vitamin C 1000mg',
    'Ascorbic Acid',
    (SELECT category_id FROM category WHERE category_name = 'Vitamins' LIMIT 1),
    'Tablet',
    '1000',
    'mg',
    'HealthPlus Pharma',
    false,
    'Store in a cool, dry place away from light',
    'Immune system support and antioxidant',
    'ACTIVE'
WHERE NOT EXISTS (SELECT 1 FROM product WHERE product_name = 'Vitamin C 1000mg');

INSERT INTO product (
    product_name, 
    generic_name, 
    category_id,
    dosage_form,
    strength,
    unit_of_measure,
    manufacturer,
    requires_prescription,
    storage_conditions,
    description,
    status
) 
SELECT 
    'Ibuprofen 400mg',
    'Ibuprofen',
    (SELECT category_id FROM category WHERE category_name = 'Pain Relief' LIMIT 1),
    'Tablet',
    '400',
    'mg',
    'MediPharm Ltd.',
    false,
    'Store at room temperature',
    'Non-steroidal anti-inflammatory drug (NSAID)',
    'ACTIVE'
WHERE NOT EXISTS (SELECT 1 FROM product WHERE product_name = 'Ibuprofen 400mg');

INSERT INTO product (
    product_name, 
    generic_name, 
    category_id,
    dosage_form,
    strength,
    unit_of_measure,
    manufacturer,
    requires_prescription,
    storage_conditions,
    description,
    status
) 
SELECT 
    'Lisinopril 10mg',
    'Lisinopril',
    (SELECT category_id FROM category WHERE category_name = 'Cardiovascular' LIMIT 1),
    'Tablet',
    '10',
    'mg',
    'CardioHealth Inc.',
    true,
    'Store at room temperature, protect from moisture',
    'ACE inhibitor for high blood pressure',
    'ACTIVE'
WHERE NOT EXISTS (SELECT 1 FROM product WHERE product_name = 'Lisinopril 10mg');

-- Sample Locations
INSERT INTO location (location_name, location_type, capacity, is_temperature_controlled, temperature_range, description)
SELECT 'Main Storage Room', 'STORAGE', 1000, true, '15-25°C', 'Primary storage facility for general medications'
WHERE NOT EXISTS (SELECT 1 FROM location WHERE location_name = 'Main Storage Room');

INSERT INTO location (location_name, location_type, capacity, is_temperature_controlled, temperature_range, description)
SELECT 'Cold Storage', 'REFRIGERATED', 200, true, '2-8°C', 'Refrigerated storage for temperature-sensitive items'
WHERE NOT EXISTS (SELECT 1 FROM location WHERE location_name = 'Cold Storage');

INSERT INTO location (location_name, location_type, capacity, is_temperature_controlled, temperature_range, description)
SELECT 'Dispensary Counter', 'DISPENSING', 100, false, 'Room Temperature', 'Front counter for customer dispensing'
WHERE NOT EXISTS (SELECT 1 FROM location WHERE location_name = 'Dispensary Counter');

-- Sample Shelves
INSERT INTO shelf (shelf_name, location_id, capacity, current_load, description)
SELECT 
    'A-01',
    (SELECT location_id FROM location WHERE location_name = 'Main Storage Room' LIMIT 1),
    100,
    0,
    'Section A, Shelf 1 - Antibiotics'
WHERE NOT EXISTS (SELECT 1 FROM shelf WHERE shelf_name = 'A-01');

INSERT INTO shelf (shelf_name, location_id, capacity, current_load, description)
SELECT 
    'A-02',
    (SELECT location_id FROM location WHERE location_name = 'Main Storage Room' LIMIT 1),
    100,
    0,
    'Section A, Shelf 2 - Pain Relief'
WHERE NOT EXISTS (SELECT 1 FROM shelf WHERE shelf_name = 'A-02');

INSERT INTO shelf (shelf_name, location_id, capacity, current_load, description)
SELECT 
    'B-01',
    (SELECT location_id FROM location WHERE location_name = 'Main Storage Room' LIMIT 1),
    100,
    0,
    'Section B, Shelf 1 - Vitamins & Supplements'
WHERE NOT EXISTS (SELECT 1 FROM shelf WHERE shelf_name = 'B-01');

INSERT INTO shelf (shelf_name, location_id, capacity, current_load, description)
SELECT 
    'C-01',
    (SELECT location_id FROM location WHERE location_name = 'Cold Storage' LIMIT 1),
    50,
    0,
    'Cold Storage Shelf 1'
WHERE NOT EXISTS (SELECT 1 FROM shelf WHERE shelf_name = 'C-01');

-- Sample Batches
INSERT INTO batch (
    batch_number,
    product_id,
    quantity,
    unit_price,
    manufacturing_date,
    expiry_date,
    supplier_name,
    status
)
SELECT 
    'BAT-AMX-001',
    (SELECT product_id FROM product WHERE product_name = 'Amoxicillin 500mg' LIMIT 1),
    500,
    2.50,
    CURRENT_DATE - INTERVAL '6 months',
    CURRENT_DATE + INTERVAL '18 months',
    'PharmaCorp Inc.',
    'ACTIVE'
WHERE NOT EXISTS (SELECT 1 FROM batch WHERE batch_number = 'BAT-AMX-001');

INSERT INTO batch (
    batch_number,
    product_id,
    quantity,
    unit_price,
    manufacturing_date,
    expiry_date,
    supplier_name,
    status
)
SELECT 
    'BAT-PAR-001',
    (SELECT product_id FROM product WHERE product_name = 'Paracetamol 500mg' LIMIT 1),
    1000,
    0.50,
    CURRENT_DATE - INTERVAL '3 months',
    CURRENT_DATE + INTERVAL '21 months',
    'MediPharm Ltd.',
    'ACTIVE'
WHERE NOT EXISTS (SELECT 1 FROM batch WHERE batch_number = 'BAT-PAR-001');

INSERT INTO batch (
    batch_number,
    product_id,
    quantity,
    unit_price,
    manufacturing_date,
    expiry_date,
    supplier_name,
    status
)
SELECT 
    'BAT-VIT-001',
    (SELECT product_id FROM product WHERE product_name = 'Vitamin C 1000mg' LIMIT 1),
    750,
    1.20,
    CURRENT_DATE - INTERVAL '2 months',
    CURRENT_DATE + INTERVAL '22 months',
    'HealthPlus Pharma',
    'ACTIVE'
WHERE NOT EXISTS (SELECT 1 FROM batch WHERE batch_number = 'BAT-VIT-001');

-- =====================================================
-- PURCHASES MODULE SAMPLE DATA
-- =====================================================

-- Sample Suppliers (using proper enum casting)
INSERT INTO supplier (
    supplier_name,
    supplier_email,
    supplier_phone,
    country,
    rating,
    active_status,
    currency
)
SELECT 
    'PharmaCorp International',
    'contact@pharmacorp.com',
    '+1-555-0101',
    'United States',
    4.5,
    'ACTIVE'::supplier_active_status_t,
    'USD'
WHERE NOT EXISTS (SELECT 1 FROM supplier WHERE supplier_email = 'contact@pharmacorp.com');

INSERT INTO supplier (
    supplier_name,
    supplier_email,
    supplier_phone,
    country,
    rating,
    active_status,
    currency
)
SELECT 
    'MediSupply Europe',
    'sales@medisupply.eu',
    '+44-20-1234-5678',
    'United Kingdom',
    4.8,
    'ACTIVE'::supplier_active_status_t,
    'GBP'
WHERE NOT EXISTS (SELECT 1 FROM supplier WHERE supplier_email = 'sales@medisupply.eu');

INSERT INTO supplier (
    supplier_name,
    supplier_email,
    supplier_phone,
    country,
    rating,
    active_status,
    currency
)
SELECT 
    'Asian Pharmaceuticals Ltd',
    'info@asianpharma.in',
    '+91-22-9876-5432',
    'India',
    4.2,
    'ACTIVE'::supplier_active_status_t,
    'INR'
WHERE NOT EXISTS (SELECT 1 FROM supplier WHERE supplier_email = 'info@asianpharma.in');

INSERT INTO supplier (
    supplier_name,
    supplier_email,
    supplier_phone,
    country,
    rating,
    active_status,
    currency
)
SELECT 
    'EuroPharma Solutions',
    'contact@europharma.de',
    '+49-30-1234-5678',
    'Germany',
    4.7,
    'ACTIVE'::supplier_active_status_t,
    'EUR'
WHERE NOT EXISTS (SELECT 1 FROM supplier WHERE supplier_email = 'contact@europharma.de');

-- Sample RFQs (Request for Quotations)
INSERT INTO rfq (
    rfq_number,
    supplier_id,
    created_date,
    expected_delivery_date,
    status,
    total_amount,
    currency,
    notes
)
SELECT 
    'RFQ-2024-001',
    (SELECT supplier_id FROM supplier WHERE supplier_name = 'PharmaCorp International' LIMIT 1),
    CURRENT_DATE - INTERVAL '10 days',
    CURRENT_DATE + INTERVAL '20 days',
    'PENDING',
    12500.00,
    'USD',
    'Urgent request for antibiotics and pain relief medications'
WHERE NOT EXISTS (SELECT 1 FROM rfq WHERE rfq_number = 'RFQ-2024-001');

INSERT INTO rfq (
    rfq_number,
    supplier_id,
    created_date,
    expected_delivery_date,
    status,
    total_amount,
    currency,
    notes
)
SELECT 
    'RFQ-2024-002',
    (SELECT supplier_id FROM supplier WHERE supplier_name = 'MediSupply Europe' LIMIT 1),
    CURRENT_DATE - INTERVAL '5 days',
    CURRENT_DATE + INTERVAL '15 days',
    'APPROVED',
    8750.00,
    'GBP',
    'Regular monthly stock replenishment'
WHERE NOT EXISTS (SELECT 1 FROM rfq WHERE rfq_number = 'RFQ-2024-002');

-- Sample Purchase Orders
INSERT INTO purchase_order (
    po_number,
    supplier_id,
    order_date,
    expected_delivery_date,
    status,
    total_amount,
    currency,
    payment_terms,
    notes
)
SELECT 
    'PO-2024-001',
    (SELECT supplier_id FROM supplier WHERE supplier_name = 'MediSupply Europe' LIMIT 1),
    CURRENT_DATE - INTERVAL '3 days',
    CURRENT_DATE + INTERVAL '12 days',
    'CONFIRMED',
    8750.00,
    'GBP',
    'Net 30',
    'Purchase order created from RFQ-2024-002'
WHERE NOT EXISTS (SELECT 1 FROM purchase_order WHERE po_number = 'PO-2024-001');

INSERT INTO purchase_order (
    po_number,
    supplier_id,
    order_date,
    expected_delivery_date,
    status,
    total_amount,
    currency,
    payment_terms,
    notes
)
SELECT 
    'PO-2024-002',
    (SELECT supplier_id FROM supplier WHERE supplier_name = 'Asian Pharmaceuticals Ltd' LIMIT 1),
    CURRENT_DATE - INTERVAL '7 days',
    CURRENT_DATE + INTERVAL '8 days',
    'IN_TRANSIT',
    15200.00,
    'INR',
    'Net 45',
    'Bulk order for generic medications'
WHERE NOT EXISTS (SELECT 1 FROM purchase_order WHERE po_number = 'PO-2024-002');

-- Success message
DO $$
BEGIN
    RAISE NOTICE '✅ Sample data inserted successfully!';
    RAISE NOTICE '📊 Inventory: Categories, Products, Batches, Locations, Shelves';
    RAISE NOTICE '🛒 Purchases: Suppliers, RFQs, Purchase Orders';
END $$;
