-- Fix Purchase Order Issues
-- 1. Add rfq_id column to link POs to RFQs
-- 2. Update existing POs with proper data

-- Add rfq_id column if it doesn't exist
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

-- Update existing purchase orders with proper data
-- First, let's create some RFQs if they don't exist
INSERT INTO request_for_quotation (rfq_id, user_id, created_date, status)
VALUES 
    (2, 1, CURRENT_DATE - INTERVAL '10 days', 'CONVERTED'),
    (3, 1, CURRENT_DATE - INTERVAL '8 days', 'CONVERTED'),
    (4, 2, CURRENT_DATE - INTERVAL '15 days', 'CONVERTED'),
    (5, 1, CURRENT_DATE - INTERVAL '5 days', 'CONVERTED'),
    (6, 2, CURRENT_DATE - INTERVAL '3 days', 'CONVERTED')
ON CONFLICT DO NOTHING;

-- Update purchase orders to link them to RFQs and fix data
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
        ELSE po_number
    END,
    order_date = COALESCE(order_date, CURRENT_DATE - INTERVAL '7 days'),
    expected_date = COALESCE(expected_date, order_date + INTERVAL '15 days'),
    total_amount = COALESCE(total_amount, 10000 + (po_id * 1000))
WHERE po_id IN (1, 2, 3, 4, 5);

-- Verify the updates
SELECT 
    po_id, 
    po_number, 
    rfq_id, 
    supplier_id, 
    requested_by, 
    order_date, 
    expected_date, 
    total_amount, 
    status 
FROM purchase_order 
ORDER BY po_id;

