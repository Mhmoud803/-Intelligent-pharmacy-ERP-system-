-- V52: Add location_id to missing_product_log and inventory_alert

-- 1. Add location_id column to missing_product_log
ALTER TABLE missing_product_log ADD COLUMN location_id UUID;

-- Backfill legacy records to the main warehouse
UPDATE missing_product_log 
SET location_id = (SELECT location_id FROM location WHERE location_type = 'MAIN_WAREHOUSE' LIMIT 1) 
WHERE location_id IS NULL;

-- 2. Add location_id column to inventory_alert
ALTER TABLE inventory_alert ADD COLUMN location_id UUID;

-- Backfill legacy records to the main warehouse
UPDATE inventory_alert 
SET location_id = (SELECT location_id FROM location WHERE location_type = 'MAIN_WAREHOUSE' LIMIT 1) 
WHERE location_id IS NULL;

-- 3. Optionally add foreign key constraints if needed
-- ALTER TABLE missing_product_log ADD CONSTRAINT fk_missing_log_location FOREIGN KEY (location_id) REFERENCES location(location_id) ON DELETE CASCADE;
-- ALTER TABLE inventory_alert ADD CONSTRAINT fk_inventory_alert_location FOREIGN KEY (location_id) REFERENCES location(location_id) ON DELETE CASCADE;
