-- Fix RFQ Tables Schema
-- This script ensures Request_for_quotaion is created before RFQ_items
-- and adds proper foreign key constraints

-- Step 1: Drop existing tables if they exist (in reverse dependency order)
DROP TABLE IF EXISTS RFQ_items CASCADE;
DROP TABLE IF EXISTS Request_for_quotaion CASCADE;

-- Step 2: Create Request_for_quotaion table FIRST
CREATE TABLE Request_for_quotaion (
  RFQ_id SERIAL PRIMARY KEY,
  user_id INTEGER,
  created_date DATE,
  status VARCHAR(50),  -- Changed from ENUM for PostgreSQL compatibility
  supplier_id INTEGER,
  CONSTRAINT fk_rfq_supplier FOREIGN KEY (supplier_id) REFERENCES supplier(supplier_id) ON DELETE SET NULL
);

-- Step 3: Create RFQ_items table AFTER Request_for_quotaion
CREATE TABLE RFQ_items (
  RFQ_item_id SERIAL PRIMARY KEY,
  RFQ_id INTEGER NOT NULL,
  Product_id INTEGER,
  Qty INTEGER,
  CONSTRAINT fk_rfq_item_rfq FOREIGN KEY (RFQ_id) 
    REFERENCES Request_for_quotaion(RFQ_id) 
    ON DELETE CASCADE
);

-- Create indexes for better performance
CREATE INDEX idx_rfq_items_rfq_id ON RFQ_items(RFQ_id);
CREATE INDEX idx_rfq_user_id ON Request_for_quotaion(user_id);
CREATE INDEX idx_rfq_status ON Request_for_quotaion(status);

-- Verify tables were created
SELECT 'Tables created successfully!' AS status;

