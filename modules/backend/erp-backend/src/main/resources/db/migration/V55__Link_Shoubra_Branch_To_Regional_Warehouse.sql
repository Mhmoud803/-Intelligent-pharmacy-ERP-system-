-- ربط فرع صيدلية شبرا بالمستودع الإقليمي لشبرا برمجياً بدون تثبيت الـ UUID
UPDATE location 
SET parent_location_id = (SELECT location_id FROM location WHERE location_name = 'مستودع شبرا') 
WHERE location_name = 'Shoubra';