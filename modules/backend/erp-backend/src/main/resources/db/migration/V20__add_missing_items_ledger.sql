CREATE TABLE missing_product_log (
    id SERIAL PRIMARY KEY,
    requested_name VARCHAR(255) NOT NULL,
    requested_qty INTEGER NOT NULL DEFAULT 1,
    status VARCHAR(50) NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_missing_product_log_status ON missing_product_log (status);
