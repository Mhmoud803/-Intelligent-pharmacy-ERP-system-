-- Create the many-to-many relationship table between request_for_quotation and Supplier
CREATE TABLE IF NOT EXISTS rfq_invited_suppliers (
    rfq_id BIGINT NOT NULL,
    supplier_id BIGINT NOT NULL,
    PRIMARY KEY (rfq_id, supplier_id),
    CONSTRAINT fk_rfq_inv_rfq FOREIGN KEY (rfq_id) REFERENCES request_for_quotation(rfq_id) ON DELETE CASCADE,
    CONSTRAINT fk_rfq_inv_supp FOREIGN KEY (supplier_id) REFERENCES Supplier(supplier_id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_rfq_inv_rfq ON rfq_invited_suppliers(rfq_id);
CREATE INDEX IF NOT EXISTS idx_rfq_inv_supp ON rfq_invited_suppliers(supplier_id);
