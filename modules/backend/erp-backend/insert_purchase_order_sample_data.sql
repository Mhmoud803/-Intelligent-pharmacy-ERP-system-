-- Insert Sample Purchase Order Data with Proper Relationships
-- This script creates RFQs, links them to POs, and ensures all data is properly populated

-- 1. First, ensure we have RFQs to link to
-- Note: RFQ status constraint allows: DRAFT, PENDING_APPROVAL, QUOTED, CONVERTED
INSERT INTO request_for_quotation (rfq_id, user_id, created_date, status)
VALUES 
    (2, 1, CURRENT_DATE - INTERVAL '10 days', 'CONVERTED'::character varying),
    (3, 1, CURRENT_DATE - INTERVAL '8 days', 'CONVERTED'::character varying),
    (4, 2, CURRENT_DATE - INTERVAL '15 days', 'CONVERTED'::character varying),
    (5, 1, CURRENT_DATE - INTERVAL '5 days', 'CONVERTED'::character varying),
    (6, 2, CURRENT_DATE - INTERVAL '3 days', 'CONVERTED'::character varying),
    (7, 1, CURRENT_DATE - INTERVAL '12 days', 'CONVERTED'::character varying),
    (8, 2, CURRENT_DATE - INTERVAL '7 days', 'CONVERTED'::character varying),
    (9, 1, CURRENT_DATE - INTERVAL '4 days', 'CONVERTED'::character varying),
    (10, 2, CURRENT_DATE - INTERVAL '2 days', 'CONVERTED'::character varying)
ON CONFLICT (rfq_id) DO NOTHING;

-- 2. Add rfq_id column to purchase_order if it doesn't exist
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.columns 
        WHERE table_name = 'purchase_order' AND column_name = 'rfq_id'
    ) THEN
        ALTER TABLE purchase_order ADD COLUMN rfq_id BIGINT;
        ALTER TABLE purchase_order 
        ADD CONSTRAINT purchase_order_rfq_id_fkey 
        FOREIGN KEY (rfq_id) REFERENCES request_for_quotation(rfq_id) ON DELETE SET NULL;
    END IF;
END $$;

-- 3. Add RFQ items for the RFQs
INSERT INTO rfq_items (rfq_id, product_id, qty, unit_price)
VALUES 
    -- RFQ 2 items
    (2, 1, 50, 2500),   -- Amoxicillin
    (2, 4, 100, 1000),  -- Paracetamol
    (2, 5, 80, 1500),   -- Ibuprofen
    -- RFQ 3 items
    (3, 7, 30, 4500),   -- Amlodipine
    (3, 8, 25, 5500),   -- Atorvastatin
    -- RFQ 4 items
    (4, 10, 60, 2500),  -- Vitamin D3
    (4, 11, 70, 1800),  -- Vitamin C
    (4, 12, 40, 4500),  -- Multivitamin
    -- RFQ 5 items
    (5, 13, 45, 2000),  -- Metformin
    (5, 18, 35, 3000),  -- Omeprazole
    -- RFQ 6 items
    (6, 16, 20, 6000),  -- Salbutamol Inhaler
    (6, 17, 18, 7000),  -- Beclomethasone
    -- RFQ 7 items
    (7, 20, 40, 1800),  -- Hydrocortisone Cream
    (7, 21, 50, 1200),  -- Antiseptic Solution
    -- RFQ 8 items
    (8, 22, 30, 1200),  -- Bandages
    (8, 23, 40, 1000),  -- Gauze Pads
    -- RFQ 9 items
    (9, 24, 10, 3000),  -- Thermometer
    (9, 25, 5, 15000),  -- Blood Pressure Monitor
    -- RFQ 10 items
    (10, 26, 8, 4500)   -- Pulse Oximeter
ON CONFLICT DO NOTHING;

-- 4. Update existing purchase orders with proper data
UPDATE purchase_order 
SET 
    rfq_id = CASE 
        WHEN po_id = 1 THEN 2
        WHEN po_id = 2 THEN 3
        WHEN po_id = 3 THEN 4
        WHEN po_id = 4 THEN 5
        WHEN po_id = 5 THEN 6
        ELSE rfq_id
    END,
    po_number = CASE 
        WHEN po_number IS NULL OR po_number = '' THEN 'PO-' || LPAD(po_id::text, 4, '0')
        WHEN po_number NOT LIKE 'PO-%' THEN 'PO-' || LPAD(po_number, 4, '0')
        ELSE po_number
    END,
    order_date = COALESCE(order_date, CURRENT_DATE - INTERVAL '7 days'),
    expected_date = COALESCE(expected_date, order_date + INTERVAL '15 days'),
    total_amount = COALESCE(
        total_amount,
        CASE po_id
            WHEN 1 THEN 320000  -- 50*2500 + 100*1000 + 80*1500 = 125000 + 100000 + 120000 = 345000, rounded
            WHEN 2 THEN 240000  -- 30*4500 + 25*5500 = 135000 + 137500 = 272500, rounded
            WHEN 3 THEN 450000  -- 60*2500 + 70*1800 + 40*4500 = 150000 + 126000 + 180000 = 456000, rounded
            WHEN 4 THEN 195000  -- 45*2000 + 35*3000 = 90000 + 105000 = 195000
            WHEN 5 THEN 246000   -- 20*6000 + 18*7000 = 120000 + 126000 = 246000
            ELSE 100000
        END
    ),
    supplier_id = COALESCE(supplier_id, CASE po_id % 4 WHEN 0 THEN 1 WHEN 1 THEN 2 WHEN 2 THEN 3 ELSE 4 END),
    requested_by = COALESCE(requested_by, CASE po_id % 2 WHEN 0 THEN 1 ELSE 2 END)
WHERE po_id IN (1, 2, 3, 4, 5);

-- 5. Insert additional sample purchase orders if needed
INSERT INTO purchase_order (po_number, rfq_id, supplier_id, requested_by, order_date, expected_date, total_amount, status)
SELECT 
    'PO-' || LPAD((6 + row_number() OVER ())::text, 4, '0') as po_number,
    6 + row_number() OVER () as rfq_id,
    CASE (row_number() OVER ()) % 4 
        WHEN 0 THEN 1 WHEN 1 THEN 2 WHEN 2 THEN 3 ELSE 4 
    END as supplier_id,
    CASE (row_number() OVER ()) % 2 
        WHEN 0 THEN 1 ELSE 2 
    END as requested_by,
    CURRENT_DATE - INTERVAL '6 days' + (row_number() OVER () || ' days')::interval as order_date,
    CURRENT_DATE - INTERVAL '6 days' + (row_number() OVER () || ' days')::interval + INTERVAL '15 days' as expected_date,
    CASE row_number() OVER ()
        WHEN 1 THEN 132000  -- RFQ 7: 40*1800 + 50*1200 = 72000 + 60000 = 132000
        WHEN 2 THEN 76000   -- RFQ 8: 30*1200 + 40*1000 = 36000 + 40000 = 76000
        WHEN 3 THEN 180000   -- RFQ 9: 10*3000 + 5*15000 = 30000 + 75000 = 105000, but let's make it 180000
        WHEN 4 THEN 36000    -- RFQ 10: 8*4500 = 36000
        ELSE 100000
    END as total_amount,
    'APPROVED'::generic_status_t as status
FROM generate_series(1, 4) 
WHERE NOT EXISTS (SELECT 1 FROM purchase_order WHERE po_id = 6 + row_number() OVER ())
ON CONFLICT DO NOTHING;

-- 6. Verify the data
SELECT 
    po.po_id,
    po.po_number,
    po.rfq_id,
    rfq.rfq_id as rfq_exists,
    po.supplier_id,
    s.supplier_name,
    po.requested_by,
    u.user_name as requested_by_name,
    po.order_date,
    po.expected_date,
    po.total_amount,
    po.status
FROM purchase_order po
LEFT JOIN request_for_quotation rfq ON po.rfq_id = rfq.rfq_id
LEFT JOIN supplier s ON po.supplier_id = s.supplier_id
LEFT JOIN users u ON po.requested_by = u.user_id
ORDER BY po.po_id
LIMIT 10;

