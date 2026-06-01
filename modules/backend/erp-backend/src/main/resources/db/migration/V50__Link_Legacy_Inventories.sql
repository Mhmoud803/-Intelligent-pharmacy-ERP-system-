-- V51: Link legacy inventory/branch locations to the main warehouse

UPDATE location 
SET parent_location_id = (
    SELECT location_id 
    FROM location 
    WHERE location_type IN ('warehouse', 'WAREHOUSE', 'MAIN_WAREHOUSE') 
    LIMIT 1
) 
WHERE location_type IN ('branch', 'BRANCH', 'INVENTORY', 'pharmacy', 'store') 
AND parent_location_id IS NULL;
