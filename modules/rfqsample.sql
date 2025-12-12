-- Sample data for Request for Quotation (RFQ) tables
-- This script inserts sample RFQs and their associated items
-- 
-- Note: Ensure you have valid product_id and user_id values in your database
-- Adjust the product_id and user_id values below to match your existing data

-- Insert sample Request for Quotations
INSERT INTO public.request_for_quotation (rfq_id, created_date, status, user_id) VALUES
    (1, '2024-01-15', 'DRAFT', 1),
    (2, '2024-01-20', 'PENDING_APPROVAL', 1),
    (3, '2024-02-01', 'CONVERTED', 2),
    (4, '2024-02-10', 'DRAFT', 1),
    (5, '2024-02-15', 'PENDING_APPROVAL', 2),
    (6, '2024-02-20', 'DRAFT', 3),
    (7, '2024-03-01', 'PENDING_APPROVAL', 1),
    (8, '2024-03-05', 'CONVERTED', 2),
    (9, '2024-03-10', 'DRAFT', 3),
    (10, '2024-03-15', 'CONVERTED', 1);

-- Insert sample RFQ Items
-- RFQ 1: Draft RFQ with 3 items
INSERT INTO public.rfq_items (rfq_item_id, product_id, qty, rfq_id) VALUES
    (1, 1, 100, 1),
    (2, 2, 50, 1),
    (3, 3, 75, 1);

-- RFQ 2: Pending Approval with 2 items
INSERT INTO public.rfq_items (rfq_item_id, product_id, qty, rfq_id) VALUES
    (4, 4, 200, 2),
    (5, 5, 150, 2);

-- RFQ 3: Converted RFQ with 4 items
INSERT INTO public.rfq_items (rfq_item_id, product_id, qty, rfq_id) VALUES
    (6, 6, 80, 3),
    (7, 7, 120, 3),
    (8, 8, 90, 3),
    (9, 9, 60, 3);

-- RFQ 4: Draft RFQ with 2 items
INSERT INTO public.rfq_items (rfq_item_id, product_id, qty, rfq_id) VALUES
    (10, 10, 300, 4),
    (11, 1, 250, 4);

-- RFQ 5: Pending Approval with 3 items
INSERT INTO public.rfq_items (rfq_item_id, product_id, qty, rfq_id) VALUES
    (12, 2, 180, 5),
    (13, 3, 200, 5),
    (14, 4, 160, 5);

-- RFQ 6: Draft RFQ with 1 item
INSERT INTO public.rfq_items (rfq_item_id, product_id, qty, rfq_id) VALUES
    (15, 5, 500, 6);

-- RFQ 7: Pending Approval with 2 items
INSERT INTO public.rfq_items (rfq_item_id, product_id, qty, rfq_id) VALUES
    (16, 6, 220, 7),
    (17, 7, 180, 7);

-- RFQ 8: Converted RFQ with 3 items
INSERT INTO public.rfq_items (rfq_item_id, product_id, qty, rfq_id) VALUES
    (18, 8, 140, 8),
    (19, 9, 110, 8),
    (20, 10, 95, 8);

-- RFQ 9: Draft RFQ with 4 items
INSERT INTO public.rfq_items (rfq_item_id, product_id, qty, rfq_id) VALUES
    (21, 1, 320, 9),
    (22, 2, 280, 9),
    (23, 3, 240, 9),
    (24, 4, 260, 9);

-- RFQ 10: Converted RFQ with 2 items
INSERT INTO public.rfq_items (rfq_item_id, product_id, qty, rfq_id) VALUES
    (25, 5, 400, 10),
    (26, 6, 350, 10);

-- Reset sequences to continue from the highest inserted ID
SELECT setval('public.request_for_quotation_rfq_id_seq', (SELECT MAX(rfq_id) FROM public.request_for_quotation));
SELECT setval('public.rfq_items_rfq_item_id_seq', (SELECT MAX(rfq_item_id) FROM public.rfq_items));



