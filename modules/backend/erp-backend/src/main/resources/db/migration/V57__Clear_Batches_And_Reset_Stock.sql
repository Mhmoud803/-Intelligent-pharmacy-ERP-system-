-- Migration to clear legacy batches and strictly reset stock state
-- to prepare for strict FEFO Whole Batch Dispatch rule enforcement.

-- 1. Clear out batches and any dependent logs.
DELETE FROM batch_transaction_log;
DELETE FROM batches_shelves;
DELETE FROM batches;

-- 2. Reset legacy node_stock (Branch Inventory levels) to 0.
UPDATE node_stock
SET available_quantity = 0;


-- 3. Reset legacy stock_level (Global aggregate cache) to 0.
UPDATE stock_level
SET on_hand_quantity = 0;

-- 4. Reset legacy warehouse_stock (Warehouse legacy inventory) to 0.
UPDATE warehouse_stock
SET quantity = 0;

