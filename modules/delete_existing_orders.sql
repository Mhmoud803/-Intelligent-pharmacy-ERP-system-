-- Delete all existing purchase orders and their related data
-- Run this in your database terminal (psql)

BEGIN;

-- 1. Delete Quality Inspections related to POs (if any)
DELETE FROM public."QualityInspection" 
WHERE "GRN_id" IN (SELECT "GRN_id" FROM public."GoodReciept" WHERE "PO_id" IN (SELECT po_id FROM public."PurchaseOrder"));

-- 2. Delete Good Receipts related to POs
DELETE FROM public."GoodReciept" 
WHERE "PO_id" IN (SELECT po_id FROM public."PurchaseOrder");

-- 3. Delete Purchase Orders
DELETE FROM public."PurchaseOrder";

-- 4. Delete related RFQ items
-- Assuming we want to clear everything to start fresh
DELETE FROM public.rfq_items;
DELETE FROM public."RFQ_items"; 

-- 5. Delete RFQs
DELETE FROM public.request_for_quotation;
DELETE FROM public."Request_for_quotaion";

-- 6. Delete Supplier Invoices
DELETE FROM public."SupplierInvoice";

COMMIT;
