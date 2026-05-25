-- =====================================================================
-- V16__refactor_warehouse_purchases_flow.sql
-- =====================================================================
-- Decouples Inventory and Purchases by introducing a central Warehouse flow.
-- =====================================================================

-- 1. Add 'is_main_warehouse' column to identify the central hub
ALTER TABLE warehouse ADD COLUMN IF NOT EXISTS is_main_warehouse BOOLEAN DEFAULT FALSE;

-- Ensure at least one warehouse is marked as main if data exists
UPDATE warehouse SET is_main_warehouse = TRUE WHERE id = 1;

-- 2. Create warehouse_purchase_order table for Warehouse-to-Purchases flow
CREATE TABLE warehouse_purchase_order (
    id BIGSERIAL PRIMARY KEY,
    warehouse_id INT NOT NULL,
    product_id INT NOT NULL,
    supplier_id INT,
    requested_qty INT NOT NULL,
    status generic_status_t DEFAULT 'OPEN',
    requested_date DATE DEFAULT CURRENT_DATE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_wpo_warehouse FOREIGN KEY (warehouse_id) REFERENCES warehouse(id) ON DELETE RESTRICT,
    CONSTRAINT fk_wpo_product FOREIGN KEY (product_id) REFERENCES products(product_id) ON DELETE RESTRICT,
    CONSTRAINT fk_wpo_supplier FOREIGN KEY (supplier_id) REFERENCES supplier(supplier_id) ON DELETE SET NULL
);

-- Index for querying open purchase orders quickly
CREATE INDEX idx_wpo_status ON warehouse_purchase_order (status);
