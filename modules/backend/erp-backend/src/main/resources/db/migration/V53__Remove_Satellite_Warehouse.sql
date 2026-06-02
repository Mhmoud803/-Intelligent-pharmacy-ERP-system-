-- V53: Remove ALL non-main warehouses and their child FK records.
-- The Main Warehouse is identified by its fixed UUID: 11111111-1111-1111-1111-111111111111
-- and by is_main_warehouse = true. Both conditions are used to be safe.

-- 1. Delete stock_level rows tied to any non-main warehouse location
DELETE FROM stock_level
WHERE location_id IN (
    SELECT location_id FROM location
    WHERE location_id != '11111111-1111-1111-1111-111111111111'
      AND location_type = 'WAREHOUSE'
);

-- 2. Delete batch rows tied to any non-main warehouse location
DELETE FROM batches
WHERE location_id IN (
    SELECT location_id FROM location
    WHERE location_id != '11111111-1111-1111-1111-111111111111'
      AND location_type = 'WAREHOUSE'
);

-- 3. Delete warehouse operational records that are NOT the main warehouse
DELETE FROM warehouse
WHERE (is_main_warehouse IS NULL OR is_main_warehouse = false)
  AND (location_id IS NULL OR location_id != '11111111-1111-1111-1111-111111111111');

-- 4. Delete all non-main location rows of type WAREHOUSE
DELETE FROM location
WHERE location_id != '11111111-1111-1111-1111-111111111111'
  AND location_type = 'WAREHOUSE';

-- 5. FALLBACK: If the Satellite Warehouse still exists (e.g. due to other FKs) 
-- and its location_id is NULL, we generate a value for it (using a fixed UUID 
-- to be safe across both Postgres and H2 SQL dialects).
INSERT INTO location (location_id, location_name, location_type, status)
SELECT '22222222-2222-2222-2222-222222222222', 'Satellite Warehouse', 'WAREHOUSE', 'ACTIVE'
WHERE EXISTS (
    SELECT 1 FROM warehouse WHERE name = 'Satellite Warehouse' AND location_id IS NULL
)
AND NOT EXISTS (
    SELECT 1 FROM location WHERE location_id = '22222222-2222-2222-2222-222222222222'
);

UPDATE warehouse 
SET location_id = '22222222-2222-2222-2222-222222222222'
WHERE name = 'Satellite Warehouse' AND location_id IS NULL;

