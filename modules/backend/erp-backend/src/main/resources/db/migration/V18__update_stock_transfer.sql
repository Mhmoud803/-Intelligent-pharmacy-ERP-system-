-- Add fields to support transfer to inventory locations
ALTER TABLE stock_transfer
    ADD COLUMN IF NOT EXISTS product_id INTEGER,
    ADD COLUMN IF NOT EXISTS destination_inventory_id BIGINT,
    ADD COLUMN IF NOT EXISTS status VARCHAR(30) DEFAULT 'IN_TRANSIT';

-- We must make destination_warehouse_id nullable since it might be an inventory branch
ALTER TABLE stock_transfer
    ALTER COLUMN destination_warehouse_id DROP NOT NULL;

-- If there is a foreign key on destination_warehouse_id, it is still valid since it references warehouse, but it will be null for inventory transfers.
