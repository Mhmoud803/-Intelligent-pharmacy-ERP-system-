-- V54: Add target_location_id to replenishment_request to support internal Sub-Warehouse routing
ALTER TABLE replenishment_request ADD COLUMN target_location_id UUID;

-- Default existing open requests to target the Main Warehouse so they aren't orphaned
UPDATE replenishment_request 
SET target_location_id = '11111111-1111-1111-1111-111111111111' 
WHERE target_location_id IS NULL;
