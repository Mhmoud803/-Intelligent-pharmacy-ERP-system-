-- Create tables for RFQ Quotations (supplier responses)
-- Run this script to create the necessary tables for AI-extracted quotation data

CREATE TABLE IF NOT EXISTS rfq_quotation (
    quotation_id BIGSERIAL PRIMARY KEY,
    rfq_id BIGINT NOT NULL,
    supplier_id INTEGER,
    supplier_name VARCHAR(255),
    rfq_number VARCHAR(100),
    quotation_date DATE,
    currency VARCHAR(10),
    subtotal NUMERIC(19, 2),
    tax NUMERIC(19, 2),
    grand_total NUMERIC(19, 2),
    delivery_lead_time_days INTEGER,
    CONSTRAINT fk_rfq_quotation_rfq FOREIGN KEY (rfq_id) REFERENCES request_for_quotation(rfq_id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS rfq_quotation_item (
    quotation_item_id BIGSERIAL PRIMARY KEY,
    quotation_id BIGINT NOT NULL,
    product_name VARCHAR(255),
    product_id INTEGER,
    quantity INTEGER,
    unit_price NUMERIC(19, 2),
    total_price NUMERIC(19, 2),
    CONSTRAINT fk_rfq_quotation_item_quotation FOREIGN KEY (quotation_id) REFERENCES rfq_quotation(quotation_id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_rfq_quotation_rfq_id ON rfq_quotation(rfq_id);
CREATE INDEX IF NOT EXISTS idx_rfq_quotation_item_quotation_id ON rfq_quotation_item(quotation_id);

-- Verify tables created
SELECT 'Tables created successfully!' as status;

