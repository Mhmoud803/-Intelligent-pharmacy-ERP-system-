-- ============================================================
-- V3: Goods Receipt & Inspection Tables
-- Creates: goods_receipt, goods_receipt_line, inspection_record
-- These are NEW tables that complement the legacy "GoodReciept"
-- and "QualityInspection" tables without modifying them.
-- ============================================================

-- 1. goods_receipt
--    Statuses: PENDING, BLOCKED, RELEASED, REJECTED
--    BLOCKED  = "Receive and Block Stock"
--    RELEASED = "Release Stock"
--    REJECTED = "Reject stock / return initiation"
CREATE TABLE IF NOT EXISTS goods_receipt (
    id                  BIGSERIAL       PRIMARY KEY,
    po_id               BIGINT,
    supplier_id         BIGINT,
    warehouse_id        BIGINT          NOT NULL,
    created_by_user_id  BIGINT,
    status              VARCHAR(30)     NOT NULL DEFAULT 'PENDING',
    received_at         TIMESTAMP       NOT NULL DEFAULT NOW(),
    created_at          TIMESTAMP       NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_gr_po
        FOREIGN KEY (po_id)             REFERENCES purchase_order(po_id)     ON DELETE SET NULL,
    CONSTRAINT fk_gr_supplier
        FOREIGN KEY (supplier_id)       REFERENCES supplier(supplier_id)     ON DELETE SET NULL,
    CONSTRAINT fk_gr_warehouse
        FOREIGN KEY (warehouse_id)      REFERENCES warehouse(id)             ON DELETE RESTRICT,
    CONSTRAINT fk_gr_created_by
        FOREIGN KEY (created_by_user_id) REFERENCES users(user_id)           ON DELETE SET NULL,
    CONSTRAINT chk_gr_status
        CHECK (status IN ('PENDING','BLOCKED','RELEASED','REJECTED'))
);

CREATE INDEX IF NOT EXISTS idx_gr_warehouse  ON goods_receipt(warehouse_id);
CREATE INDEX IF NOT EXISTS idx_gr_po         ON goods_receipt(po_id);
CREATE INDEX IF NOT EXISTS idx_gr_status     ON goods_receipt(status);

-- 2. goods_receipt_line
CREATE TABLE IF NOT EXISTS goods_receipt_line (
    id                  BIGSERIAL       PRIMARY KEY,
    goods_receipt_id    BIGINT          NOT NULL,
    product_id          INTEGER         NOT NULL,
    batch_number        VARCHAR(50),
    expiry_date         DATE,
    qty_received        INTEGER         NOT NULL,
    CONSTRAINT fk_grl_receipt
        FOREIGN KEY (goods_receipt_id)  REFERENCES goods_receipt(id)         ON DELETE CASCADE,
    CONSTRAINT fk_grl_product
        FOREIGN KEY (product_id)        REFERENCES products(product_id)      ON DELETE RESTRICT
);

CREATE INDEX IF NOT EXISTS idx_grl_goods_receipt ON goods_receipt_line(goods_receipt_id);
CREATE INDEX IF NOT EXISTS idx_grl_product       ON goods_receipt_line(product_id);

-- 3. inspection_record
--    Statuses: PENDING, PASSED, FAILED
CREATE TABLE IF NOT EXISTS inspection_record (
    id                      BIGSERIAL       PRIMARY KEY,
    goods_receipt_id        BIGINT          NOT NULL,
    inspected_by_user_id    BIGINT,
    status                  VARCHAR(30)     NOT NULL DEFAULT 'PENDING',
    inspected_at            TIMESTAMP,
    notes                   TEXT,
    CONSTRAINT fk_ir_goods_receipt
        FOREIGN KEY (goods_receipt_id)      REFERENCES goods_receipt(id)     ON DELETE CASCADE,
    CONSTRAINT fk_ir_inspected_by
        FOREIGN KEY (inspected_by_user_id)  REFERENCES users(user_id)       ON DELETE SET NULL,
    CONSTRAINT chk_ir_status
        CHECK (status IN ('PENDING','PASSED','FAILED'))
);

CREATE INDEX IF NOT EXISTS idx_ir_goods_receipt ON inspection_record(goods_receipt_id);
CREATE INDEX IF NOT EXISTS idx_ir_status        ON inspection_record(status);
