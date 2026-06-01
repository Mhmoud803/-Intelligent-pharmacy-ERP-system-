-- V48__Refactor_Batch_Location.sql
-- Refactor Batches to be strictly tied to a location.
-- Dropping pharmacy_inventory in favor of single source of truth on batches.

ALTER TABLE batches 
ADD COLUMN location_id UUID,
ADD COLUMN quantity INTEGER NOT NULL DEFAULT 0;

ALTER TABLE batches 
ADD CONSTRAINT fk_batches_location 
FOREIGN KEY (location_id) REFERENCES location(location_id);

-- Drop the mapping table as batches now directly map to locations
DROP TABLE IF EXISTS pharmacy_inventory CASCADE;
