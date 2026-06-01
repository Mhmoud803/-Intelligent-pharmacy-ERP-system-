CREATE TABLE product_addition_request (
    id BIGSERIAL PRIMARY KEY,
    missing_log_id BIGINT,
    requested_name VARCHAR(255) NOT NULL,
    description TEXT,
    requesting_location_id UUID NOT NULL,
    current_assigned_location_id UUID,
    resolved_product_id UUID,
    status VARCHAR(50) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_requesting_location FOREIGN KEY (requesting_location_id) REFERENCES location(location_id),
    CONSTRAINT fk_assigned_location FOREIGN KEY (current_assigned_location_id) REFERENCES location(location_id),
    CONSTRAINT fk_resolved_product FOREIGN KEY (resolved_product_id) REFERENCES products(product_id),
    CONSTRAINT fk_missing_log FOREIGN KEY (missing_log_id) REFERENCES missing_product_log(id)
);

CREATE INDEX idx_product_addition_request_assigned ON product_addition_request(current_assigned_location_id);
CREATE INDEX idx_product_addition_request_status ON product_addition_request(status);
