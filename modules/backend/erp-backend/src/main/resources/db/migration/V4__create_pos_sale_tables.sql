-- ============================================================
-- V4: Point of Sale (POS) Transaction Tables
-- Creates: sale_transaction, sale_transaction_item
-- Records every pharmacy sale for inventory deduction and
-- AI demand forecasting.
-- ============================================================

-- 1. sale_transaction (header / receipt)
--    Statuses:  COMPLETED, REFUNDED, VOIDED
--    Payments:  CASH, CREDIT_CARD, DEBIT_CARD, INSURANCE, MOBILE_PAYMENT
CREATE TABLE IF NOT EXISTS sale_transaction (
    sale_id                 BIGSERIAL       PRIMARY KEY,
    location_id             INTEGER         NOT NULL,
    cashier_id              INTEGER,
    payment_method          VARCHAR(20)     NOT NULL,
    status                  VARCHAR(20)     NOT NULL DEFAULT 'COMPLETED',
    total_amount            NUMERIC(12,2)   NOT NULL,
    discount                NUMERIC(12,2),
    net_amount              NUMERIC(12,2)   NOT NULL,
    transaction_timestamp   TIMESTAMP       NOT NULL DEFAULT NOW(),
    notes                   TEXT,
    CONSTRAINT fk_st_location
        FOREIGN KEY (location_id)   REFERENCES location(location_id)    ON DELETE RESTRICT,
    CONSTRAINT fk_st_cashier
        FOREIGN KEY (cashier_id)    REFERENCES users(user_id)           ON DELETE SET NULL,
    CONSTRAINT chk_st_status
        CHECK (status IN ('COMPLETED','REFUNDED','VOIDED')),
    CONSTRAINT chk_st_payment_method
        CHECK (payment_method IN ('CASH','CREDIT_CARD','DEBIT_CARD','INSURANCE','MOBILE_PAYMENT'))
);

CREATE INDEX IF NOT EXISTS idx_st_location   ON sale_transaction(location_id);
CREATE INDEX IF NOT EXISTS idx_st_timestamp  ON sale_transaction(transaction_timestamp);
CREATE INDEX IF NOT EXISTS idx_st_status     ON sale_transaction(status);

-- 2. sale_transaction_item (line items per product sold)
CREATE TABLE IF NOT EXISTS sale_transaction_item (
    sale_item_id    BIGSERIAL       PRIMARY KEY,
    sale_id         BIGINT          NOT NULL,
    product_id      INTEGER         NOT NULL,
    batch_id        INTEGER,
    quantity_sold   INTEGER         NOT NULL,
    unit_price      NUMERIC(10,2)   NOT NULL,
    discount        NUMERIC(10,2),
    line_total      NUMERIC(12,2)   NOT NULL,
    CONSTRAINT fk_sti_sale
        FOREIGN KEY (sale_id)       REFERENCES sale_transaction(sale_id)     ON DELETE CASCADE,
    CONSTRAINT fk_sti_product
        FOREIGN KEY (product_id)    REFERENCES products(product_id)          ON DELETE RESTRICT,
    CONSTRAINT fk_sti_batch
        FOREIGN KEY (batch_id)      REFERENCES batches(batch_id)             ON DELETE SET NULL
);

CREATE INDEX IF NOT EXISTS idx_sti_sale      ON sale_transaction_item(sale_id);
CREATE INDEX IF NOT EXISTS idx_sti_product   ON sale_transaction_item(product_id);

-- Composite index: optimizes the most common AI/reporting query
-- "total quantity sold per product per time window"
CREATE INDEX IF NOT EXISTS idx_sti_product_sale
    ON sale_transaction_item(product_id, sale_id);


