-- Migration script to update Supplier table column sizes
-- This allows storing longer values including Arabic text

-- Update supplier_name from VARCHAR(30) to VARCHAR(100)
ALTER TABLE supplier 
    ALTER COLUMN supplier_name TYPE VARCHAR(100);

-- Update supplier_email from VARCHAR(30) to VARCHAR(100)
ALTER TABLE supplier 
    ALTER COLUMN supplier_email TYPE VARCHAR(100);

-- Update country from VARCHAR(30) to VARCHAR(50)
ALTER TABLE supplier 
    ALTER COLUMN country TYPE VARCHAR(50);

-- Update currency from VARCHAR(30) to VARCHAR(10)
ALTER TABLE supplier 
    ALTER COLUMN currency TYPE VARCHAR(10);

-- Note: supplier_phone remains VARCHAR(30) which is sufficient

