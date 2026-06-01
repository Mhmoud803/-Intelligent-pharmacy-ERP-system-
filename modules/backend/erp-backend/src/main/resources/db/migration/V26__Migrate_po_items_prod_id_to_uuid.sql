-- V26: Migrate purchase_order_item.prod_id from INTEGER to UUID
-- The PurchaseOrderItem entity was updated to use UUID for productId.
-- This migration drops the old integer column and adds a UUID column.

-- Step 1: Drop the old integer column (no FK constraint exists on it per schema inspection)
ALTER TABLE IF EXISTS purchase_order_item DROP COLUMN IF EXISTS prod_id;

-- Step 2: Add the new UUID column
ALTER TABLE IF EXISTS purchase_order_item ADD COLUMN prod_id UUID;