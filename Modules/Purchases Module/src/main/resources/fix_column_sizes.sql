-- Fix column sizes for Supplier table to accommodate Arabic text
-- Run this script in PostgreSQL to update the existing schema

ALTER TABLE supplier 
    ALTER COLUMN supplier_name TYPE VARCHAR(100),
    ALTER COLUMN supplier_email TYPE VARCHAR(100),
    ALTER COLUMN country TYPE VARCHAR(50),
    ALTER COLUMN currency TYPE VARCHAR(10);

