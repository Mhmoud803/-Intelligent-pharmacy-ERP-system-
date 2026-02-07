-- Sample Warehouse Requests (Replenishment Requests) for testing
-- These requests will have status 'OPEN' (pending) and can be converted to RFQ

-- Ensure we have products to reference
-- Using products from inventory sample data (product_id 1-26)

-- Delete existing sample warehouse requests to avoid conflicts
DELETE FROM replenishment_request WHERE rep_id >= 100 AND rep_id < 200;

-- Insert sample warehouse requests with OPEN status (pending)
-- These can be converted to RFQ by clicking the button
-- Note: rep_id is auto-generated, so we don't specify it
INSERT INTO replenishment_request (req_loc_id, product_id, requested_qty, requested_date, status)
VALUES
    -- Request 1: Amoxicillin needed at Downtown Branch
    (2, 1, 50, CURRENT_DATE - INTERVAL '5 days', 'OPEN'::generic_status_t),
    
    -- Request 2: Paracetamol needed at North Branch
    (3, 2, 100, CURRENT_DATE - INTERVAL '4 days', 'OPEN'::generic_status_t),
    
    -- Request 3: Vitamin D3 needed at South Branch
    (4, 3, 75, CURRENT_DATE - INTERVAL '3 days', 'OPEN'::generic_status_t),
    
    -- Request 4: Amlodipine needed at Downtown Branch
    (2, 4, 30, CURRENT_DATE - INTERVAL '2 days', 'OPEN'::generic_status_t),
    
    -- Request 5: Metformin needed at North Branch
    (3, 5, 60, CURRENT_DATE - INTERVAL '1 day', 'OPEN'::generic_status_t),
    
    -- Request 6: Salbutamol Inhaler needed at South Branch
    (4, 6, 25, CURRENT_DATE, 'OPEN'::generic_status_t),
    
    -- Request 7: Omeprazole needed at Downtown Branch
    (2, 7, 40, CURRENT_DATE, 'OPEN'::generic_status_t),
    
    -- Request 8: Hydrocortisone Cream needed at North Branch
    (3, 8, 35, CURRENT_DATE, 'OPEN'::generic_status_t),
    
    -- Request 9: Bandages needed at South Branch
    (4, 9, 150, CURRENT_DATE, 'OPEN'::generic_status_t),
    
    -- Request 10: Blood Pressure Monitor needed at Downtown Branch
    (2, 10, 5, CURRENT_DATE, 'OPEN'::generic_status_t),
    
    -- Request 11: Azithromycin needed at North Branch
    (3, 11, 45, CURRENT_DATE, 'OPEN'::generic_status_t),
    
    -- Request 12: Ibuprofen needed at South Branch
    (4, 12, 80, CURRENT_DATE, 'OPEN'::generic_status_t);

-- Reset sequence if needed
SELECT setval('replenishment_request_rep_id_seq', (SELECT COALESCE(MAX(rep_id), 0) FROM replenishment_request), true);

-- Verify inserted data
SELECT 
    r.rep_id,
    r.req_loc_id,
    l.location_name,
    r.product_id,
    p.name as product_name,
    r.requested_qty,
    r.requested_date,
    r.status
FROM replenishment_request r
LEFT JOIN location l ON r.req_loc_id = l.location_id
LEFT JOIN products p ON r.product_id = p.product_id
WHERE r.rep_id >= (SELECT COALESCE(MAX(rep_id) - 11, 1) FROM replenishment_request)
ORDER BY r.rep_id DESC
LIMIT 12;

