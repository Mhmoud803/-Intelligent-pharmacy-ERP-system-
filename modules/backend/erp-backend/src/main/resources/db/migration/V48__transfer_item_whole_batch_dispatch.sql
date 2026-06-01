-- Whole-batch dispatch: track requested vs actually dispatched quantities
ALTER TABLE transfer_item
    ADD COLUMN IF NOT EXISTS requested_quantity INTEGER;

ALTER TABLE transfer_item
    ADD COLUMN IF NOT EXISTS dispatched_quantity INTEGER;

UPDATE transfer_item
SET requested_quantity = quantity
WHERE requested_quantity IS NULL;
