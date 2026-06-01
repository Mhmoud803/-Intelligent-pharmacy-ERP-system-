-- Fix stock_request table columns to use proper UUID types
-- Drop and recreate the table to fix type mismatches
DROP TABLE IF EXISTS stock_request CASCADE;

CREATE TABLE stock_request (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    product_id UUID NOT NULL,
    requested_quantity INTEGER NOT NULL,
    requester_location_id UUID NOT NULL,
    assigned_location_id UUID,
    current_state VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    po_id BIGINT,
    rfq_id BIGINT,
    stock_transfer_id BIGINT,
    FOREIGN KEY (product_id) REFERENCES products(product_id),
    FOREIGN KEY (requester_location_id) REFERENCES location(location_id),
    FOREIGN KEY (assigned_location_id) REFERENCES location(location_id)
);
