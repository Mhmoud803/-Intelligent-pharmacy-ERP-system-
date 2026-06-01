-- 1. Ensure the Main Warehouse Location exists
INSERT INTO location (location_id, location_name, location_type, is_direct_to_main, status)
SELECT '11111111-1111-1111-1111-111111111111', 'المستودع الرئيسي', 'WAREHOUSE', false, 'ACTIVE'
WHERE NOT EXISTS (
    SELECT 1 FROM location WHERE location_id = '11111111-1111-1111-1111-111111111111'
);

-- 2. Update the warehouse record to link to the location
UPDATE warehouse
SET location_id = '11111111-1111-1111-1111-111111111111'
WHERE id = 1;
