-- Sample data for Replenishment Request
-- This script inserts sample Replenishment Requests
-- 
-- Note: Ensure you have valid req_loc_id, product_id, and supplier_id values in your database
-- Adjust the values below to match your existing data if necessary

-- Insert sample Replenishment Requests
INSERT INTO public.replenishment_request (rep_id, req_loc_id, product_id, requested_date, requested_qty, status, supplier_id) VALUES
    (1, 1, 1, '2024-01-10', 50, 'DRAFT', 1),
    (2, 1, 2, '2024-01-12', 100, 'OPEN', 1),
    (3, 2, 3, '2024-01-15', 75, 'APPROVED', 2),
    (4, 2, 4, '2024-01-20', 200, 'REJECTED', 3),
    (5, 3, 5, '2024-01-25', 150, 'CLOSED', 2);

-- Reset sequence to continue from the highest inserted ID
SELECT setval('public.replenishment_request_rep_id_seq', (SELECT MAX(rep_id) FROM public.replenishment_request));
