-- Create replenishment_request table for Warehouse Requests
-- This table stores warehouse replenishment requests

-- First, ensure the generic_status_t enum type exists
-- If it doesn't exist, create it
DO $$ 
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'generic_status_t') THEN
        CREATE TYPE generic_status_t AS ENUM ('DRAFT', 'OPEN', 'APPROVED', 'REJECTED', 'CLOSED', 'CANCELLED');
    END IF;
END $$;

-- Create the replenishment_request table
CREATE TABLE IF NOT EXISTS replenishment_request (
    rep_id SERIAL PRIMARY KEY,
    req_loc_id INTEGER NOT NULL,
    supplier_id INTEGER,
    product_id INTEGER NOT NULL,
    status generic_status_t NOT NULL DEFAULT 'OPEN',
    requested_qty INTEGER NOT NULL,
    requested_date DATE NOT NULL DEFAULT CURRENT_DATE
);

-- Add comments for documentation
COMMENT ON TABLE replenishment_request IS 'Stores warehouse replenishment requests';
COMMENT ON COLUMN replenishment_request.rep_id IS 'Primary key - request ID';
COMMENT ON COLUMN replenishment_request.req_loc_id IS 'Location ID requesting replenishment';
COMMENT ON COLUMN replenishment_request.supplier_id IS 'Supplier ID (nullable)';
COMMENT ON COLUMN replenishment_request.product_id IS 'Product ID being requested';
COMMENT ON COLUMN replenishment_request.status IS 'Request status (OPEN, APPROVED, REJECTED, etc.)';
COMMENT ON COLUMN replenishment_request.requested_qty IS 'Quantity requested';
COMMENT ON COLUMN replenishment_request.requested_date IS 'Date when request was created';

-- Create indexes for better query performance
CREATE INDEX IF NOT EXISTS idx_replenishment_request_location ON replenishment_request(req_loc_id);
CREATE INDEX IF NOT EXISTS idx_replenishment_request_product ON replenishment_request(product_id);
CREATE INDEX IF NOT EXISTS idx_replenishment_request_status ON replenishment_request(status);
CREATE INDEX IF NOT EXISTS idx_replenishment_request_supplier ON replenishment_request(supplier_id);

-- Success message
DO $$
BEGIN
    RAISE NOTICE '✅ Table replenishment_request created successfully!';
END $$;

