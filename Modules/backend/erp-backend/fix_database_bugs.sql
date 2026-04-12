-- Fix Database Bugs
-- This script fixes schema mismatches between entities and database tables

-- 1. Fix purchase_order.po_number: Change from INTEGER to VARCHAR
--    The entity expects String but database has integer
--    Handle both integer and existing string values
DO $$
BEGIN
    -- Check if column is integer type
    IF EXISTS (
        SELECT 1 FROM information_schema.columns 
        WHERE table_name = 'purchase_order' 
        AND column_name = 'po_number' 
        AND data_type = 'integer'
    ) THEN
        -- Convert integer values to string format
        UPDATE purchase_order 
        SET po_number = 'PO-' || po_number::text 
        WHERE po_number IS NOT NULL;
        
        -- Alter column type
        ALTER TABLE purchase_order 
        ALTER COLUMN po_number TYPE VARCHAR(100) USING po_number::text;
    ELSIF EXISTS (
        SELECT 1 FROM information_schema.columns 
        WHERE table_name = 'purchase_order' 
        AND column_name = 'po_number' 
        AND data_type = 'character varying'
    ) THEN
        -- Already VARCHAR, just ensure length is sufficient
        ALTER TABLE purchase_order 
        ALTER COLUMN po_number TYPE VARCHAR(100);
    END IF;
END $$;

-- 2. Note: total_amount is kept as INTEGER (matches entity and DTO)
--    No change needed for total_amount

-- 3. Fix request_for_quotation.status: Add 'QUOTED' status to the constraint
--    The code uses QUOTED status but constraint doesn't allow it
ALTER TABLE request_for_quotation 
DROP CONSTRAINT IF EXISTS request_for_quotation_status_check;

ALTER TABLE request_for_quotation 
ADD CONSTRAINT request_for_quotation_status_check 
CHECK (status::text = ANY (ARRAY['DRAFT'::character varying, 'PENDING_APPROVAL'::character varying, 'QUOTED'::character varying, 'CONVERTED'::character varying]::text[]));

-- 4. Ensure rfq_quotation tables exist (create if they don't)
CREATE TABLE IF NOT EXISTS rfq_quotation (
    quotation_id BIGSERIAL PRIMARY KEY,
    rfq_id BIGINT NOT NULL,
    supplier_id INTEGER,
    supplier_name VARCHAR(255),
    rfq_number VARCHAR(100),
    quotation_date DATE,
    currency VARCHAR(10),
    subtotal NUMERIC(19, 2),
    tax NUMERIC(19, 2),
    grand_total NUMERIC(19, 2),
    delivery_lead_time_days INTEGER,
    CONSTRAINT fk_rfq_quotation_rfq FOREIGN KEY (rfq_id) REFERENCES request_for_quotation(rfq_id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS rfq_quotation_item (
    quotation_item_id BIGSERIAL PRIMARY KEY,
    quotation_id BIGINT NOT NULL,
    product_name VARCHAR(255),
    product_id INTEGER,
    quantity INTEGER,
    unit_price NUMERIC(19, 2),
    total_price NUMERIC(19, 2),
    CONSTRAINT fk_rfq_quotation_item_quotation FOREIGN KEY (quotation_id) REFERENCES rfq_quotation(quotation_id) ON DELETE CASCADE
);

-- 5. Create indexes for better performance
CREATE INDEX IF NOT EXISTS idx_rfq_quotation_rfq_id ON rfq_quotation(rfq_id);
CREATE INDEX IF NOT EXISTS idx_rfq_quotation_item_quotation_id ON rfq_quotation_item(quotation_id);

-- 6. Verify changes
SELECT 'Database fixes applied successfully!' as status;
SELECT table_name, column_name, data_type 
FROM information_schema.columns 
WHERE table_name IN ('purchase_order', 'request_for_quotation', 'rfq_quotation', 'rfq_quotation_item')
AND column_name IN ('po_number', 'total_amount', 'status', 'rfq_id')
ORDER BY table_name, column_name;

