-- Update script to add missing columns to PurchaseOrder table
-- Run this in your database terminal (psql)

-- Add columns to "PurchaseOrder" table (Quoted, Mixed Case)
ALTER TABLE public."PurchaseOrder" ADD COLUMN IF NOT EXISTS warehouse VARCHAR(255);
ALTER TABLE public."PurchaseOrder" ADD COLUMN IF NOT EXISTS payment_terms VARCHAR(255);
ALTER TABLE public."PurchaseOrder" ADD COLUMN IF NOT EXISTS notes TEXT;

-- Add columns to purchase_order table (Unquoted, Snake Case) - just in case
ALTER TABLE public.purchase_order ADD COLUMN IF NOT EXISTS warehouse VARCHAR(255);
ALTER TABLE public.purchase_order ADD COLUMN IF NOT EXISTS payment_terms VARCHAR(255);
ALTER TABLE public.purchase_order ADD COLUMN IF NOT EXISTS notes TEXT;
