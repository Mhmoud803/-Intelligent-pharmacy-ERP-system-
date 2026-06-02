-- 1. Normalize all location_type values to UPPERCASE to prevent future mismatches
UPDATE location 
SET location_type = UPPER(location_type);

-- 2. Link 'Shoubra' branch to 'مستودع شبرا' dynamically (Seed Data for dev environment)
UPDATE location 
SET parent_location_id = (SELECT location_id FROM location WHERE location_name = 'مستودع شبرا' LIMIT 1) 
WHERE location_name = 'Shoubra' 
  AND parent_location_id IS NULL;
