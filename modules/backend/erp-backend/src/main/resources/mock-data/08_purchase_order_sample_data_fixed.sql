-- Insert Sample Purchase Order Data with Proper Relationships
-- Fixed version with correct data types and constraints

-- 1. Add rfq_id column to purchase_order if it doesn't exist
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

-- 2. Create RFQs with proper status (using generic_status_t enum)
-- Note: generic_status_t has: DRAFT, OPEN, APPROVED, REJECTED, CLOSED, CANCELLED
-- Use CLOSED for converted RFQs
INSERT INTO request_for_quotation (rfq_id, user_id, created_date, status)
VALUES 
    (2, 1, CURRENT_DATE - INTERVAL '10 days', 'CLOSED'::generic_status_t),
    (3, 1, CURRENT_DATE - INTERVAL '8 days', 'CLOSED'::generic_status_t),
    (4, 2, CURRENT_DATE - INTERVAL '15 days', 'CLOSED'::generic_status_t),
    (5, 1, CURRENT_DATE - INTERVAL '5 days', 'CLOSED'::generic_status_t),
    (6, 2, CURRENT_DATE - INTERVAL '3 days', 'CLOSED'::generic_status_t),
    (7, 1, CURRENT_DATE - INTERVAL '12 days', 'CLOSED'::generic_status_t),
    (8, 2, CURRENT_DATE - INTERVAL '7 days', 'CLOSED'::generic_status_t),
    (9, 1, CURRENT_DATE - INTERVAL '4 days', 'CLOSED'::generic_status_t),
    (10, 2, CURRENT_DATE - INTERVAL '2 days', 'CLOSED'::generic_status_t)
ON CONFLICT DO NOTHING;

-- 3. Add RFQ items (rfq_items table doesn't have unit_price, only qty)
INSERT INTO rfq_items (rfq_id, product_id, qty)
VALUES 
    -- RFQ 2 items
    (2, 1, 50),   -- Amoxicillin
    (2, 4, 100),  -- Paracetamol
    (2, 5, 80),   -- Ibuprofen
    -- RFQ 3 items
    (3, 7, 30),   -- Amlodipine
    (3, 8, 25),   -- Atorvastatin
    -- RFQ 4 items
    (4, 10, 60),  -- Vitamin D3
    (4, 11, 70),  -- Vitamin C
    (4, 12, 40),  -- Multivitamin
    -- RFQ 5 items
    (5, 13, 45),  -- Metformin
    (5, 18, 35),  -- Omeprazole
    -- RFQ 6 items
    (6, 16, 20),  -- Salbutamol Inhaler
    (6, 17, 18),  -- Beclomethasone
    -- RFQ 7 items
    (7, 20, 40),  -- Hydrocortisone Cream
    (7, 21, 50),  -- Antiseptic Solution
    -- RFQ 8 items
    (8, 22, 30),  -- Bandages
    (8, 23, 40),  -- Gauze Pads
    -- RFQ 9 items
    (9, 24, 10),  -- Thermometer
    (9, 25, 5),   -- Blood Pressure Monitor
    -- RFQ 10 items
    (10, 26, 8)   -- Pulse Oximeter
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
        WHEN po_id = 6 THEN 7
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
            WHEN 1 THEN 320000  -- Estimated based on RFQ 2 items
            WHEN 2 THEN 240000  -- Estimated based on RFQ 3 items
            WHEN 3 THEN 450000  -- Estimated based on RFQ 4 items
            WHEN 4 THEN 195000  -- Estimated based on RFQ 5 items
            WHEN 5 THEN 246000  -- Estimated based on RFQ 6 items
            WHEN 6 THEN 132000  -- Estimated based on RFQ 7 items
            ELSE 100000
        END
    ),
    supplier_id = COALESCE(supplier_id, CASE po_id % 4 WHEN 0 THEN 1 WHEN 1 THEN 2 WHEN 2 THEN 3 ELSE 4 END),
    requested_by = COALESCE(requested_by, CASE po_id % 2 WHEN 0 THEN 1 ELSE 2 END)
WHERE po_id IN (1, 2, 3, 4, 5, 6);

-- 5. Insert additional sample purchase orders
INSERT INTO purchase_order (po_number, rfq_id, supplier_id, requested_by, order_date, expected_date, total_amount, status)
VALUES 
    ('PO-0010', 8, 1, 1, CURRENT_DATE - INTERVAL '6 days', CURRENT_DATE + INTERVAL '9 days', 76000, 'APPROVED'::generic_status_t),
    ('PO-0011', 9, 2, 2, CURRENT_DATE - INTERVAL '4 days', CURRENT_DATE + INTERVAL '11 days', 180000, 'APPROVED'::generic_status_t),
    ('PO-0012', 10, 3, 1, CURRENT_DATE - INTERVAL '2 days', CURRENT_DATE + INTERVAL '13 days', 36000, 'APPROVED'::generic_status_t)
ON CONFLICT (po_number) DO NOTHING;

-- 6. Verify the data
SELECT 
    po.po_id,
    po.po_number,
    po.rfq_id,
    CASE WHEN rfq.rfq_id IS NOT NULL THEN 'Yes' ELSE 'No' END as rfq_linked,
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

