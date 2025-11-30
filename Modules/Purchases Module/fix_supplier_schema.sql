-- Fix Supplier table column sizes to accommodate longer values
-- Run this script to update existing database schema

-- Update supplier_name from VARCHAR(30) to VARCHAR(100)
ALTER TABLE IF EXISTS supplier 
    ALTER COLUMN supplier_name TYPE VARCHAR(100);

-- Update supplier_email from VARCHAR(30) to VARCHAR(100)  
ALTER TABLE IF EXISTS supplier 
    ALTER COLUMN supplier_email TYPE VARCHAR(100);

-- Update country from VARCHAR(30) to VARCHAR(50)
ALTER TABLE IF EXISTS supplier 
    ALTER COLUMN country TYPE VARCHAR(50);

-- Update currency from VARCHAR(30) to VARCHAR(10)
ALTER TABLE IF EXISTS supplier 
    ALTER COLUMN currency TYPE VARCHAR(10);

-- supplier_phone remains VARCHAR(30) which is sufficient

-- Verify the changes
SELECT 
    column_name, 
    data_type, 
    character_maximum_length 
FROM information_schema.columns 
WHERE table_name = 'supplier' 
    AND column_name IN ('supplier_name', 'supplier_email', 'country', 'currency', 'supplier_phone')
ORDER BY column_name;

