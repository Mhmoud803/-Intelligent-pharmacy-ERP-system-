-- Insert sample warehouse requests for testing
-- Make sure you have products and locations in your database first

-- Sample warehouse request 1
INSERT INTO replenishment_request (
    req_loc_id,
    product_id,
    requested_qty,
    requested_date,
    status
)
SELECT 
    1,  -- Location ID (adjust based on your location table)
    (SELECT product_id FROM products LIMIT 1),  -- First product
    100,
    CURRENT_DATE - INTERVAL '2 days',
    'OPEN'::generic_status_t
WHERE NOT EXISTS (
    SELECT 1 FROM replenishment_request 
    WHERE req_loc_id = 1 
    AND product_id = (SELECT product_id FROM products LIMIT 1)
    AND status = 'OPEN'::generic_status_t
);

-- Sample warehouse request 2
INSERT INTO replenishment_request (
    req_loc_id,
    product_id,
    supplier_id,
    requested_qty,
    requested_date,
    status
)
SELECT 
    1,
    (SELECT product_id FROM products LIMIT 1 OFFSET 1),  -- Second product
    (SELECT supplier_id FROM supplier LIMIT 1),  -- First supplier
    50,
    CURRENT_DATE - INTERVAL '1 day',
    'OPEN'::generic_status_t
WHERE NOT EXISTS (
    SELECT 1 FROM replenishment_request 
    WHERE req_loc_id = 1 
    AND product_id = (SELECT product_id FROM products LIMIT 1 OFFSET 1)
    AND status = 'OPEN'::generic_status_t
);

-- Sample approved request
INSERT INTO replenishment_request (
    req_loc_id,
    product_id,
    requested_qty,
    requested_date,
    status
)
SELECT 
    1,
    (SELECT product_id FROM products LIMIT 1 OFFSET 2),  -- Third product
    75,
    CURRENT_DATE - INTERVAL '5 days',
    'APPROVED'::generic_status_t
WHERE NOT EXISTS (
    SELECT 1 FROM replenishment_request 
    WHERE req_loc_id = 1 
    AND product_id = (SELECT product_id FROM products LIMIT 1 OFFSET 2)
    AND status = 'APPROVED'::generic_status_t
);

-- Success message
DO $$
DECLARE
    request_count INTEGER;
BEGIN
    SELECT COUNT(*) INTO request_count FROM replenishment_request;
    RAISE NOTICE '✅ Sample warehouse requests inserted!';
    RAISE NOTICE '📊 Total requests in database: %', request_count;
END $$;

