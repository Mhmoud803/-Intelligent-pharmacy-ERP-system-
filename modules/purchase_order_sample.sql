-- Sample data for public.purchase_order and required referenced rows
-- Run with: psql -U postgres -d pharmacydb -f purchase_order_sample.sql

BEGIN;

-- 1) Ensure minimal roles exist (so users can reference them)
INSERT INTO public.roles (role_id, role_name)
VALUES
  (1, 'Admin'),
  (2, 'Procurement'),
  (3, 'Viewer')
ON CONFLICT (role_id) DO NOTHING;

-- 2) Ensure minimal locations exist (users.reference location_id must exist)
INSERT INTO public.location (location_id, location_name, location_type, status, address, is_direct_to_main, parent_location_id, parent_location)
VALUES
  (1, 'Main Warehouse', 'WAREHOUSE', 'ACTIVE', '1 Main St', true, NULL, NULL),
  (2, 'Branch A', 'BRANCH', 'ACTIVE', '10 Branch Ave', false, NULL, NULL)
ON CONFLICT (location_id) DO NOTHING;

-- 3) Insert sample suppliers
INSERT INTO public.supplier (supplier_id, supplier_name, supplier_phone, supplier_email, country, currency, rating, active_status)
VALUES
  (1001, 'Acme Pharmaceuticals', '+1-555-0101', 'sales@acmepharma.com', 'USA', 'USD', 4.50, 'ACTIVE'),
  (1002, 'Global Meds Ltd', '+44-20-5555-010', 'contact@globalmeds.co.uk', 'UK', 'GBP', 4.70, 'ACTIVE'),
  (1003, 'Local Supplier', '+962-7-1234567', 'info@localsupplier.jo', 'Jordan', 'JOD', 3.90, 'INACTIVE')
ON CONFLICT (supplier_id) DO NOTHING;

-- 4) Insert sample users (referencing roles and locations inserted above)
INSERT INTO public.users (user_id, created_at, email, full_name, location_id, password_hash, phone, role_id, status, user_name)
VALUES
  (2001, '2025-01-15 09:00:00', 'alice@example.com', 'Alice Smith', 1, '$2b$10$examplehash1', '+1-555-0001', 2, 'ACTIVE', 'alice.smith'),
  (2002, '2025-02-20 10:30:00', 'bob@example.com', 'Bob Jones', 2, '$2b$10$examplehash2', '+44-20-0002', 3, 'ACTIVE', 'bob.jones'),
  (2003, '2025-03-05 14:15:00', 'carol@example.com', 'Carol White', 1, '$2b$10$examplehash3', '+962-7-0003', 2, 'SUSPENDED', 'carol.white')
ON CONFLICT (user_id) DO NOTHING;

-- 5) Insert sample purchase orders
INSERT INTO public.purchase_order
  (expected_date, order_date, po_number, requested_by, status, supplier_id, total_amount, warehouse, payment_terms, notes)
VALUES
  ('2025-12-10', '2025-12-01', 10001, 2001, 'PENDING', 1001, 12500, 'Main Warehouse', 'Net 30', 'Urgent restock of analgesics.'),
  ('2025-11-30', '2025-11-20', 10002, 2002, 'APPROVED', 1002, 52000, 'Central Depot', 'Net 60', 'Quarterly bulk order for antibiotics.'),
  ('2025-10-05', '2025-09-20', 10003, 2001, 'CONVERTED', 1001, 7800, 'Branch A', 'Immediate payment', 'Converted from RFQ #457.'),
  ('2025-08-01', '2025-07-15', 10004, NULL, 'CANCELLED', NULL, 0, 'Main Warehouse', 'N/A', 'Order cancelled due to pricing dispute.'),
  ('2025-09-15', '2025-09-01', 10005, 2003, 'COMPLETED', 1003, 2400, 'Branch B', 'Net 15', 'Routine replenishment.'),
  ('2026-01-15', '2025-12-20', 10006, 2002, 'PENDING', 1002, 33000, 'Central Depot', 'Net 45', 'Seasonal demand for cold/flu supplies.'),
  ('2025-12-20', '2025-12-10', 10007, NULL, 'APPROVED', 1001, 1500, 'Main Warehouse', 'Net 30', 'One-off order.'),
  ('2025-11-01', '2025-10-25', 10008, 2001, 'COMPLETED', NULL, 4600, 'Branch C', 'Net 30', 'Supplier to be assigned later.');

-- 6) Advance sequences so future default inserts don't collide with explicit IDs used above
SELECT setval('public.roles_role_id_seq', COALESCE((SELECT MAX(role_id) FROM public.roles), 1));
SELECT setval('public.location_location_id_seq', COALESCE((SELECT MAX(location_id) FROM public.location), 1));
SELECT setval('public.supplier_supplier_id_seq', COALESCE((SELECT MAX(supplier_id) FROM public.supplier), 1));
SELECT setval('public.users_user_id_seq', COALESCE((SELECT MAX(user_id) FROM public.users), 1));
SELECT setval('public.purchase_order_po_id_seq', COALESCE((SELECT MAX(po_id) FROM public.purchase_order), 1));

COMMIT;