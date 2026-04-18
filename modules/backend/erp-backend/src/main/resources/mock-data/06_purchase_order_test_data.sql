-- Purchase Order Test Data
-- This script inserts realistic test data for the Purchase Order page
-- Run this script after ensuring suppliers exist in the database

-- Note: The po_number column is INTEGER in the database schema
-- We'll use numeric values that can be formatted as PO-XXXX on the frontend
-- Or update the database schema to use VARCHAR for po_number

-- Clear existing test data (optional - comment out if you want to keep existing data)
-- DELETE FROM purchase_order WHERE po_number::text LIKE '1001%';

-- Test Data: Various statuses and scenarios
-- Using numeric po_number values (can be formatted as PO-1001, PO-1002, etc. in frontend)

-- 1. PENDING Order (can be approved or cancelled)
INSERT INTO purchase_order (
    po_number,
    order_date,
    expected_date,
    supplier_id,
    requested_by,
    status,
    total_amount
)
SELECT 
    'PO-1001',
    CURRENT_DATE - INTERVAL '2 days',
    NULL, -- No expected date for pending orders
    (SELECT supplier_id FROM supplier WHERE supplier_name LIKE '%PharmaCorp%' LIMIT 1),
    1, -- User ID
    'PENDING',
    12500
WHERE NOT EXISTS (SELECT 1 FROM purchase_order WHERE po_number = 'PO-1001');

-- 2. APPROVED Order - On Time (due in future)
INSERT INTO purchase_order (
    po_number,
    order_date,
    expected_date,
    supplier_id,
    requested_by,
    status,
    total_amount
)
SELECT 
    'PO-1002',
    CURRENT_DATE - INTERVAL '5 days',
    CURRENT_DATE + INTERVAL '10 days', -- 15 days total, 10 days remaining
    (SELECT supplier_id FROM supplier WHERE supplier_name LIKE '%MediSupply%' LIMIT 1),
    1,
    'APPROVED',
    8750
WHERE NOT EXISTS (SELECT 1 FROM purchase_order WHERE po_number = 'PO-1002');

-- 3. APPROVED Order - Due Today
INSERT INTO purchase_order (
    po_number,
    order_date,
    expected_date,
    supplier_id,
    requested_by,
    status,
    total_amount
)
SELECT 
    'PO-1003',
    CURRENT_DATE - INTERVAL '7 days',
    CURRENT_DATE, -- Due today
    (SELECT supplier_id FROM supplier WHERE supplier_name LIKE '%Asian%' LIMIT 1),
    2,
    'APPROVED',
    15200
WHERE NOT EXISTS (SELECT 1 FROM purchase_order WHERE po_number = 'PO-1003');

-- 4. APPROVED Order - Delayed (past due date)
INSERT INTO purchase_order (
    po_number,
    order_date,
    expected_date,
    supplier_id,
    requested_by,
    status,
    total_amount
)
SELECT 
    'PO-1004',
    CURRENT_DATE - INTERVAL '20 days',
    CURRENT_DATE - INTERVAL '3 days', -- 3 days delayed
    (SELECT supplier_id FROM supplier WHERE supplier_name LIKE '%EuroPharma%' LIMIT 1),
    1,
    'APPROVED',
    18900
WHERE NOT EXISTS (SELECT 1 FROM purchase_order WHERE po_number = 'PO-1004');

-- 5. CONVERTED Order (In Progress - converted to Goods Receipt)
INSERT INTO purchase_order (
    po_number,
    order_date,
    expected_date,
    supplier_id,
    requested_by,
    status,
    total_amount
)
SELECT 
    'PO-1005',
    CURRENT_DATE - INTERVAL '12 days',
    CURRENT_DATE + INTERVAL '3 days',
    (SELECT supplier_id FROM supplier WHERE supplier_name LIKE '%PharmaCorp%' LIMIT 1),
    1,
    'CONVERTED',
    11200
WHERE NOT EXISTS (SELECT 1 FROM purchase_order WHERE po_number = 'PO-1005');

-- 6. COMPLETED Order (fully received and settled)
INSERT INTO purchase_order (
    po_number,
    order_date,
    expected_date,
    supplier_id,
    requested_by,
    status,
    total_amount
)
SELECT 
    'PO-1006',
    CURRENT_DATE - INTERVAL '30 days',
    CURRENT_DATE - INTERVAL '15 days', -- Was delivered on time
    (SELECT supplier_id FROM supplier WHERE supplier_name LIKE '%MediSupply%' LIMIT 1),
    2,
    'COMPLETED',
    9600
WHERE NOT EXISTS (SELECT 1 FROM purchase_order WHERE po_number = 'PO-1006');

-- 7. CANCELLED Order
INSERT INTO purchase_order (
    po_number,
    order_date,
    expected_date,
    supplier_id,
    requested_by,
    status,
    total_amount
)
SELECT 
    'PO-1007',
    CURRENT_DATE - INTERVAL '8 days',
    NULL,
    (SELECT supplier_id FROM supplier WHERE supplier_name LIKE '%Asian%' LIMIT 1),
    1,
    'CANCELLED',
    7500
WHERE NOT EXISTS (SELECT 1 FROM purchase_order WHERE po_number = 'PO-1007');

-- 8. APPROVED Order - Short lead time (7 days)
INSERT INTO purchase_order (
    po_number,
    order_date,
    expected_date,
    supplier_id,
    requested_by,
    status,
    total_amount
)
SELECT 
    'PO-1008',
    CURRENT_DATE - INTERVAL '2 days',
    CURRENT_DATE + INTERVAL '5 days', -- 7 days total, 5 days remaining
    (SELECT supplier_id FROM supplier WHERE supplier_name LIKE '%EuroPharma%' LIMIT 1),
    2,
    'APPROVED',
    13400
WHERE NOT EXISTS (SELECT 1 FROM purchase_order WHERE po_number = 'PO-1008');

-- 9. APPROVED Order - Long lead time (30 days)
INSERT INTO purchase_order (
    po_number,
    order_date,
    expected_date,
    supplier_id,
    requested_by,
    status,
    total_amount
)
SELECT 
    'PO-1009',
    CURRENT_DATE - INTERVAL '10 days',
    CURRENT_DATE + INTERVAL '20 days', -- 30 days total, 20 days remaining
    (SELECT supplier_id FROM supplier WHERE supplier_name LIKE '%PharmaCorp%' LIMIT 1),
    1,
    'APPROVED',
    22500
WHERE NOT EXISTS (SELECT 1 FROM purchase_order WHERE po_number = 'PO-1009');

-- 10. PENDING Order - Recent
INSERT INTO purchase_order (
    po_number,
    order_date,
    expected_date,
    supplier_id,
    requested_by,
    status,
    total_amount
)
SELECT 
    'PO-1010',
    CURRENT_DATE,
    NULL,
    (SELECT supplier_id FROM supplier WHERE supplier_name LIKE '%MediSupply%' LIMIT 1),
    2,
    'PENDING',
    6800
WHERE NOT EXISTS (SELECT 1 FROM purchase_order WHERE po_number = 'PO-1010');

-- Summary
SELECT 
    status,
    COUNT(*) as count,
    SUM(total_amount) as total_value
FROM purchase_order
WHERE po_number IN ('PO-1001', 'PO-1002', 'PO-1003', 'PO-1004', 'PO-1005', 'PO-1006', 'PO-1007', 'PO-1008', 'PO-1009', 'PO-1010')
GROUP BY status
ORDER BY status;

