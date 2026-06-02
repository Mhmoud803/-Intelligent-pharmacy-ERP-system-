-- Fix orphaned batches that were created from Purchase Orders without a location_id
-- We assign them to the Main Warehouse using the system's hardcoded default UUID
UPDATE batches 
SET location_id = '11111111-1111-1111-1111-111111111111' 
WHERE location_id IS NULL;

-- Fix orphaned stock_level records that were created without a location_id
UPDATE stock_level 
SET location_id = '11111111-1111-1111-1111-111111111111' 
WHERE location_id IS NULL;
