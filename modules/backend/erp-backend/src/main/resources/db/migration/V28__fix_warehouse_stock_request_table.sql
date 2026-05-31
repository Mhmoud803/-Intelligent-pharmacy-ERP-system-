-- Rename or recreate warehouse stock request table to avoid collision with inventory stock_request table.
CREATE TABLE IF NOT EXISTS warehouse_stock_request (
    id                  BIGSERIAL   PRIMARY KEY,
    node_id             BIGINT      NOT NULL,
    product_id          UUID        NOT NULL,
    requested_quantity  INTEGER     NOT NULL CHECK (requested_quantity > 0),
    status              VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    source_description  VARCHAR(255),
    created_at          TIMESTAMP   NOT NULL DEFAULT NOW(),
    resolved_at         TIMESTAMP,
    CONSTRAINT fk_wsr_node
        FOREIGN KEY (node_id)    REFERENCES inventory_node(id)  ON DELETE CASCADE,
    CONSTRAINT fk_wsr_product
        FOREIGN KEY (product_id) REFERENCES products(product_id) ON DELETE RESTRICT,
    CONSTRAINT chk_wsr_status
        CHECK (status IN ('PENDING', 'FULFILLED', 'REDIRECTED', 'ESCALATED'))
);

CREATE INDEX IF NOT EXISTS idx_wsr_node   ON warehouse_stock_request(node_id);
CREATE INDEX IF NOT EXISTS idx_wsr_status ON warehouse_stock_request(status);
