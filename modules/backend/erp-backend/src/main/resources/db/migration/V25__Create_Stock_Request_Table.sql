CREATE TABLE stock_request (
    id UUID PRIMARY KEY,
    product_id UUID NOT NULL,
    requested_quantity INTEGER NOT NULL,
    requester_location_id UUID NOT NULL,
    assigned_location_id UUID,
    current_state VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    FOREIGN KEY (product_id) REFERENCES products(product_id),
    FOREIGN KEY (requester_location_id) REFERENCES location(location_id),
    FOREIGN KEY (assigned_location_id) REFERENCES location(location_id)
);
