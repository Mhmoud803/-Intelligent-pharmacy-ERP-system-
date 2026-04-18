-- Sample Inventory Data for Pharmacy ERP System
-- This script inserts sample products, categories, locations, and stock levels

-- 1. Insert Measurement Units
INSERT INTO measurement_units (m_id, name, is_base_unit, con_fact, description, sympol)
VALUES 
    (1, 'Piece', true, 1, 'Single unit', 'pcs'),
    (2, 'Box', false, 1, 'Box of items', 'box'),
    (3, 'Bottle', false, 1, 'Bottle container', 'bottle'),
    (4, 'Strip', false, 1, 'Strip of tablets', 'strip'),
    (5, 'Vial', false, 1, 'Vial container', 'vial'),
    (6, 'Tube', false, 1, 'Tube container', 'tube')
ON CONFLICT DO NOTHING;

-- Reset sequence if needed
SELECT setval('measurement_units_m_id_seq', (SELECT MAX(m_id) FROM measurement_units), true);

-- 2. Insert Categories
INSERT INTO categories (cat_id, name, description)
VALUES 
    (1, 'Antibiotics', 'Antibacterial medications'),
    (2, 'Pain Relief', 'Analgesics and pain management'),
    (3, 'Cardiovascular', 'Heart and blood pressure medications'),
    (4, 'Vitamins', 'Nutritional supplements'),
    (5, 'Diabetes', 'Diabetes management medications'),
    (6, 'Respiratory', 'Asthma and respiratory medications'),
    (7, 'Digestive', 'Gastrointestinal medications'),
    (8, 'Dermatology', 'Skin care products'),
    (9, 'First Aid', 'First aid supplies'),
    (10, 'Medical Devices', 'Medical equipment and devices')
ON CONFLICT DO NOTHING;

-- Reset sequence if needed
SELECT setval('categories_cat_id_seq', (SELECT MAX(cat_id) FROM categories), true);

-- 3. Insert Locations
-- Note: location_type enum values: warehouse, branch, supplier, hub, other
INSERT INTO location (location_id, location_name, location_type, address, status, is_direct_to_main)
VALUES 
    (1, 'Main Warehouse', 'warehouse', '123 Main Street, Cairo', 'ACTIVE', true),
    (2, 'Downtown Pharmacy', 'branch', '456 Downtown Ave, Cairo', 'ACTIVE', false),
    (3, 'North Branch', 'branch', '789 North Road, Cairo', 'ACTIVE', false),
    (4, 'South Branch', 'branch', '321 South Street, Cairo', 'ACTIVE', false),
    (5, 'Storage Zone A', 'hub', 'Warehouse Zone A', 'ACTIVE', false)
ON CONFLICT DO NOTHING;

-- Reset sequence if needed
SELECT setval('location_location_id_seq', (SELECT MAX(location_id) FROM location), true);

-- 4. Insert Products (Pharmacy Items)
-- Note: Using 'concentration' instead of 'strength', and name can be up to 200 chars
INSERT INTO products (product_id, name, barcode, sku, scientific_name, description, cost, selling_price, is_drug, controlled_substance, measurement_unit_id, manufacturer, concentration)
VALUES 
    -- Antibiotics
    (1, 'Amoxicillin 500mg', '1234567890123', 'AMX-500-001', 'Amoxicillin', 'Broad-spectrum antibiotic', 1500, 2500, true, false, 4, 'PharmaCorp', '500mg'),
    (2, 'Azithromycin 250mg', '1234567890124', 'AZI-250-001', 'Azithromycin', 'Macrolide antibiotic', 2000, 3500, true, false, 4, 'MediPharm', '250mg'),
    (3, 'Ciprofloxacin 500mg', '1234567890125', 'CIP-500-001', 'Ciprofloxacin', 'Fluoroquinolone antibiotic', 1800, 3000, true, false, 4, 'HealthCare Inc', '500mg'),
    
    -- Pain Relief
    (4, 'Paracetamol 500mg', '1234567890126', 'PAR-500-001', 'Paracetamol', 'Pain and fever relief', 500, 1000, true, false, 4, 'Generic Pharma', '500mg'),
    (5, 'Ibuprofen 400mg', '1234567890127', 'IBU-400-001', 'Ibuprofen', 'Anti-inflammatory pain relief', 800, 1500, true, false, 4, 'PharmaCorp', '400mg'),
    (6, 'Aspirin 100mg', '1234567890128', 'ASP-100-001', 'Acetylsalicylic Acid', 'Cardiovascular protection', 300, 800, true, false, 4, 'MediPharm', '100mg'),
    
    -- Cardiovascular
    (7, 'Amlodipine 5mg', '1234567890129', 'AML-5-001', 'Amlodipine', 'Calcium channel blocker for hypertension', 2500, 4500, true, false, 4, 'CardioPharm', '5mg'),
    (8, 'Atorvastatin 20mg', '1234567890130', 'ATO-20-001', 'Atorvastatin', 'Cholesterol lowering medication', 3000, 5500, true, false, 4, 'HealthCare Inc', '20mg'),
    (9, 'Metoprolol 50mg', '1234567890131', 'MET-50-001', 'Metoprolol', 'Beta blocker for heart conditions', 2200, 4000, true, false, 4, 'CardioPharm', '50mg'),
    
    -- Vitamins
    (10, 'Vitamin D3 1000IU', '1234567890132', 'VIT-D3-001', 'Cholecalciferol', 'Vitamin D supplement', 1200, 2500, false, false, 3, 'NutriPharm', '1000IU'),
    (11, 'Vitamin C 1000mg', '1234567890133', 'VIT-C-001', 'Ascorbic Acid', 'Immune system support', 800, 1800, false, false, 3, 'NutriPharm', '1000mg'),
    (12, 'Multivitamin Complex', '1234567890134', 'VIT-MULTI-001', 'Multivitamin', 'Complete vitamin supplement', 2500, 4500, false, false, 2, 'HealthCare Inc', 'Complex'),
    
    -- Diabetes
    (13, 'Metformin 500mg', '1234567890135', 'MET-500-001', 'Metformin', 'Type 2 diabetes medication', 1000, 2000, true, false, 4, 'DiabetPharm', '500mg'),
    (14, 'Glucose Test Strips', '1234567890136', 'GLU-STRIP-001', 'Glucose Test Strips', 'Blood glucose monitoring', 5000, 8500, false, false, 2, 'MediDevices', '50 strips'),
    (15, 'Insulin Pen 100IU', '1234567890137', 'INS-PEN-001', 'Insulin', 'Rapid-acting insulin', 15000, 25000, true, false, 5, 'DiabetPharm', '100IU'),
    
    -- Respiratory
    (16, 'Salbutamol Inhaler', '1234567890138', 'SAL-INH-001', 'Salbutamol', 'Bronchodilator for asthma', 3500, 6000, true, false, 1, 'RespPharm', '100mcg'),
    (17, 'Beclomethasone Inhaler', '1234567890139', 'BEC-INH-001', 'Beclomethasone', 'Corticosteroid inhaler', 4000, 7000, true, false, 1, 'RespPharm', '250mcg'),
    
    -- Digestive
    (18, 'Omeprazole 20mg', '1234567890140', 'OME-20-001', 'Omeprazole', 'Proton pump inhibitor', 1500, 3000, true, false, 4, 'DigestPharm', '20mg'),
    (19, 'Lactulose Syrup', '1234567890141', 'LAC-SYR-001', 'Lactulose', 'Laxative syrup', 1200, 2500, true, false, 3, 'DigestPharm', '500ml'),
    
    -- Dermatology
    (20, 'Hydrocortisone Cream 1%', '1234567890142', 'HYD-CRM-001', 'Hydrocortisone', 'Topical corticosteroid', 800, 1800, true, false, 6, 'DermPharm', '1%'),
    (21, 'Antiseptic Solution', '1234567890143', 'ANT-SOL-001', 'Povidone-Iodine', 'Wound antiseptic', 600, 1200, false, false, 3, 'FirstAid Corp', '100ml'),
    
    -- First Aid
    (22, 'Bandages Pack', '1234567890144', 'BAN-PACK-001', 'Bandages', 'Assorted bandages', 500, 1200, false, false, 2, 'FirstAid Corp', '50 pcs'),
    (23, 'Gauze Pads', '1234567890145', 'GAU-PAD-001', 'Gauze', 'Sterile gauze pads', 400, 1000, false, false, 2, 'FirstAid Corp', '100 pcs'),
    (24, 'Thermometer Digital', '1234567890146', 'THM-DIG-001', 'Digital Thermometer', 'Digital body thermometer', 1500, 3000, false, false, 1, 'MediDevices', 'Digital'),
    
    -- Medical Devices
    (25, 'Blood Pressure Monitor', '1234567890147', 'BPM-001', 'BP Monitor', 'Digital blood pressure monitor', 8000, 15000, false, false, 1, 'MediDevices', 'Digital'),
    (26, 'Pulse Oximeter', '1234567890148', 'POX-001', 'Pulse Oximeter', 'Finger pulse oximeter', 2000, 4500, false, false, 1, 'MediDevices', 'Digital')
ON CONFLICT DO NOTHING;

-- Reset sequence if needed
SELECT setval('products_product_id_seq', (SELECT MAX(product_id) FROM products), true);

-- 5. Link Products to Categories
INSERT INTO products_categories (product_id, cat_id)
VALUES 
    -- Antibiotics
    (1, 1), (2, 1), (3, 1),
    -- Pain Relief
    (4, 2), (5, 2), (6, 2),
    -- Cardiovascular
    (7, 3), (8, 3), (9, 3),
    -- Vitamins
    (10, 4), (11, 4), (12, 4),
    -- Diabetes
    (13, 5), (14, 5), (15, 5),
    -- Respiratory
    (16, 6), (17, 6),
    -- Digestive
    (18, 7), (19, 7),
    -- Dermatology
    (20, 8), (21, 8),
    -- First Aid
    (22, 9), (23, 9),
    -- Medical Devices
    (24, 10), (25, 10), (26, 10)
ON CONFLICT DO NOTHING;

-- 6. Insert Stock Levels for Main Warehouse
-- Note: stock_type enum values: available, reserved, quarantine, damaged (lowercase)
INSERT INTO location_stock_level (product_id, location_id, stock_type, on_hand_quantity, dispatch_method)
VALUES 
    (1, 1, 'available', 500, 'FIFO'),
    (2, 1, 'available', 300, 'FIFO'),
    (3, 1, 'available', 400, 'FIFO'),
    (4, 1, 'available', 1000, 'FIFO'),
    (5, 1, 'available', 800, 'FIFO'),
    (6, 1, 'available', 1200, 'FIFO'),
    (7, 1, 'available', 250, 'FIFO'),
    (8, 1, 'available', 200, 'FIFO'),
    (9, 1, 'available', 300, 'FIFO'),
    (10, 1, 'available', 600, 'FIFO'),
    (11, 1, 'available', 700, 'FIFO'),
    (12, 1, 'available', 400, 'FIFO'),
    (13, 1, 'available', 450, 'FIFO'),
    (14, 1, 'available', 150, 'FIFO'),
    (15, 1, 'available', 100, 'FIFO'),
    (16, 1, 'available', 200, 'FIFO'),
    (17, 1, 'available', 180, 'FIFO'),
    (18, 1, 'available', 350, 'FIFO'),
    (19, 1, 'available', 280, 'FIFO'),
    (20, 1, 'available', 320, 'FIFO'),
    (21, 1, 'available', 500, 'FIFO'),
    (22, 1, 'available', 200, 'FIFO'),
    (23, 1, 'available', 300, 'FIFO'),
    (24, 1, 'available', 50, 'FIFO'),
    (25, 1, 'available', 30, 'FIFO'),
    (26, 1, 'available', 40, 'FIFO')
ON CONFLICT DO NOTHING;

-- 7. Insert Stock Levels for Downtown Pharmacy
INSERT INTO location_stock_level (product_id, location_id, stock_type, on_hand_quantity, dispatch_method)
VALUES 
    (1, 2, 'available', 50, 'FIFO'),
    (4, 2, 'available', 100, 'FIFO'),
    (5, 2, 'available', 80, 'FIFO'),
    (10, 2, 'available', 60, 'FIFO'),
    (11, 2, 'available', 70, 'FIFO'),
    (20, 2, 'available', 40, 'FIFO'),
    (21, 2, 'available', 50, 'FIFO'),
    (22, 2, 'available', 30, 'FIFO'),
    (24, 2, 'available', 10, 'FIFO')
ON CONFLICT DO NOTHING;

-- 8. Insert Sample Batches (Optional - for products with expiry dates)
-- Note: stock_type enum values: available, reserved, quarantine, damaged (lowercase)
-- Using NULL for supplier_id since suppliers may not exist yet
INSERT INTO batches (batch_id, product_id, location_id, batch_number, expiry_date, quantity, cost, supplier_id, receiving_date, stock_type)
VALUES 
    (1, 1, 1, 'AMX-2024-001', '2025-12-31', 200, 1500, NULL, '2024-01-15', 'available'),
    (2, 1, 1, 'AMX-2024-002', '2026-06-30', 300, 1500, NULL, '2024-06-01', 'available'),
    (3, 4, 1, 'PAR-2024-001', '2026-12-31', 500, 500, NULL, '2024-02-01', 'available'),
    (4, 4, 1, 'PAR-2024-002', '2027-01-31', 500, 500, NULL, '2024-07-01', 'available'),
    (5, 10, 1, 'VIT-D3-2024-001', '2026-12-31', 300, 1200, NULL, '2024-03-01', 'available'),
    (6, 13, 1, 'MET-2024-001', '2026-06-30', 250, 1000, NULL, '2024-04-01', 'available'),
    (7, 18, 1, 'OME-2024-001', '2026-09-30', 200, 1500, NULL, '2024-05-01', 'available')
ON CONFLICT DO NOTHING;

-- Reset sequence if needed
SELECT setval('batches_batch_id_seq', (SELECT MAX(batch_id) FROM batches), true);

-- Verification Query
SELECT 
    'Sample data inserted successfully!' as status,
    (SELECT COUNT(*) FROM products) as total_products,
    (SELECT COUNT(*) FROM categories) as total_categories,
    (SELECT COUNT(*) FROM location) as total_locations,
    (SELECT COUNT(*) FROM location_stock_level) as total_stock_levels,
    (SELECT COUNT(*) FROM batches) as total_batches;
