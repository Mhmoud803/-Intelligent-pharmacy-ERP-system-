-- V14__add_pos_purchases_odoo_integration.sql

-- ==========================================
-- PHASE 1: Alter Existing Tables
-- ==========================================

-- Add role-based access control to the users table
ALTER TABLE users 
ADD COLUMN IF NOT EXISTS roles VARCHAR(255);

-- Add Odoo and GS1 integration fields to products
ALTER TABLE products 
ADD COLUMN IF NOT EXISTS odoo_product_id INTEGER,
ADD COLUMN IF NOT EXISTS gs1_code VARCHAR(50);

-- Add Odoo mapping and Egyptian Tax Authority fields to suppliers
ALTER TABLE suppliers 
ADD COLUMN IF NOT EXISTS odoo_supplier_id INTEGER,
ADD COLUMN IF NOT EXISTS tax_id VARCHAR(50);

-- ==========================================
-- PHASE 2: Create New Tables
-- ==========================================

-- 1. Inventory: Batches (Tracking FEFO)
CREATE TABLE IF NOT EXISTS batches (
    batch_id SERIAL PRIMARY KEY,
    product_id INTEGER NOT NULL,
    location_id INTEGER,
    batch_number VARCHAR(50) NOT NULL,
    quantity INTEGER DEFAULT 0,
    cost NUMERIC(10, 2),
    supplier_id INTEGER,
    manufacturing_date DATE,
    expiry_date DATE NOT NULL,
    receiving_date DATE DEFAULT CURRENT_DATE,
    CONSTRAINT fk_batch_product FOREIGN KEY (product_id) REFERENCES products(product_id) ON DELETE CASCADE,
    CONSTRAINT fk_batch_supplier FOREIGN KEY (supplier_id) REFERENCES suppliers(supplier_id) ON DELETE SET NULL
);

-- Index for fast FEFO lookups
CREATE INDEX IF NOT EXISTS idx_batches_expiry ON batches(expiry_date);
CREATE INDEX IF NOT EXISTS idx_batches_product ON batches(product_id);

-- 2. Purchases: Purchase Orders & Lines
CREATE TABLE IF NOT EXISTS purchase_orders (
    po_id SERIAL PRIMARY KEY,
    supplier_id INTEGER NOT NULL,
    order_date DATE DEFAULT CURRENT_DATE,
    expected_delivery_date DATE,
    status VARCHAR(50) DEFAULT 'DRAFT',
    total_amount NUMERIC(15, 2) DEFAULT 0.0,
    created_by VARCHAR(100),
    CONSTRAINT fk_po_supplier FOREIGN KEY (supplier_id) REFERENCES suppliers(supplier_id) ON DELETE RESTRICT
);

CREATE TABLE IF NOT EXISTS purchase_order_lines (
    line_id SERIAL PRIMARY KEY,
    po_id INTEGER NOT NULL,
    product_id INTEGER NOT NULL,
    quantity INTEGER NOT NULL,
    unit_price NUMERIC(10, 2) NOT NULL,
    tax_type VARCHAR(20) DEFAULT '0', -- Egyptian Tax Mapping (0% or 14%)
    CONSTRAINT fk_pol_po FOREIGN KEY (po_id) REFERENCES purchase_orders(po_id) ON DELETE CASCADE,
    CONSTRAINT fk_pol_product FOREIGN KEY (product_id) REFERENCES products(product_id) ON DELETE RESTRICT
);

-- 3. POS: Receipts & Lines
CREATE TABLE IF NOT EXISTS receipts (
    receipt_id SERIAL PRIMARY KEY,
    receipt_number VARCHAR(50) UNIQUE NOT NULL,
    transaction_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    total_amount NUMERIC(15, 2) NOT NULL,
    payment_method VARCHAR(50),
    cashier_name VARCHAR(100),
    odoo_sync_status VARCHAR(50) DEFAULT 'PENDING'
);

CREATE TABLE IF NOT EXISTS receipt_lines (
    line_id SERIAL PRIMARY KEY,
    receipt_id INTEGER NOT NULL,
    product_id INTEGER NOT NULL,
    batch_id INTEGER,
    quantity INTEGER NOT NULL,
    unit_price NUMERIC(10, 2) NOT NULL,
    line_total NUMERIC(15, 2) NOT NULL,
    CONSTRAINT fk_rl_receipt FOREIGN KEY (receipt_id) REFERENCES receipts(receipt_id) ON DELETE CASCADE,
    CONSTRAINT fk_rl_product FOREIGN KEY (product_id) REFERENCES products(product_id) ON DELETE RESTRICT,
    CONSTRAINT fk_rl_batch FOREIGN KEY (batch_id) REFERENCES batches(batch_id) ON DELETE SET NULL
);

-- ==========================================
-- PHASE 3: Seed Data & Defaults
-- ==========================================

-- 1. Upgrade Admin User with new roles required for the dashboard
UPDATE users 
SET roles = 'GENERAL_MANAGER,PHARMACIST,ACCOUNTANT,PURCHASES_OFFICER,INVENTORY_MANAGER' 
WHERE username = 'admin';

-- 2. Seed Default Tax configurations for existing suppliers (Fallback for ETA Sync)
UPDATE suppliers 
SET tax_id = '000-000-000', odoo_supplier_id = 0 
WHERE tax_id IS NULL;
