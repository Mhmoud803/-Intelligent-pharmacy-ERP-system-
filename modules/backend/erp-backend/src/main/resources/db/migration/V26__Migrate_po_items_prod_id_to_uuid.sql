-- V26: Migrate po_items.prod_id from INTEGER to UUID
-- The PurchaseOrderItem entity was updated to use UUID for productId.
-- This migration drops the old integer column and adds a UUID column.

-- Step 1: Drop the old integer column (no FK constraint exists on it per schema inspection)
ALTER TABLE po_items DROP COLUMN IF EXISTS prod_id;

-- Step 2: Add the new UUID column
ALTER TABLE po_items ADD COLUMN prod_id UUID;
