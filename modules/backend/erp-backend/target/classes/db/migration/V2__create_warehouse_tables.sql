-- ============================================================
-- V2: Warehouse Module Tables
-- Creates: warehouse, warehouse_transfer, transfer_item,
--          stock_transfer, movement, reorder_level
-- ============================================================

-- 1. warehouse
CREATE TABLE IF NOT EXISTS warehouse (
    id              BIGSERIAL       PRIMARY KEY,
    name            VARCHAR(100)    NOT NULL,
    location        VARCHAR(255),
    capacity        INTEGER,
    CONSTRAINT uq_warehouse_name UNIQUE (name)
);

-- 2. warehouse_transfer
CREATE TABLE IF NOT EXISTS warehouse_transfer (
    id                       BIGSERIAL       PRIMARY KEY,
    source_warehouse_id      BIGINT          NOT NULL,
    destination_warehouse_id BIGINT          NOT NULL,
    transfer_date            DATE            NOT NULL DEFAULT CURRENT_DATE,
    total_quantity           INTEGER         NOT NULL DEFAULT 0,
    status                   VARCHAR(30)     NOT NULL DEFAULT 'PENDING',
    CONSTRAINT fk_wt_source_warehouse
        FOREIGN KEY (source_warehouse_id) REFERENCES warehouse(id) ON DELETE RESTRICT,
    CONSTRAINT fk_wt_dest_warehouse
        FOREIGN KEY (destination_warehouse_id) REFERENCES warehouse(id) ON DELETE RESTRICT,
    CONSTRAINT chk_wt_status
        CHECK (status IN ('PENDING','IN_TRANSIT','COMPLETED','CANCELLED'))
);

CREATE INDEX IF NOT EXISTS idx_wt_source_warehouse   ON warehouse_transfer(source_warehouse_id);
CREATE INDEX IF NOT EXISTS idx_wt_dest_warehouse     ON warehouse_transfer(destination_warehouse_id);
CREATE INDEX IF NOT EXISTS idx_wt_status             ON warehouse_transfer(status);

-- 3. transfer_item  (child of warehouse_transfer; CASCADE on delete)
CREATE TABLE IF NOT EXISTS transfer_item (
    id                      BIGSERIAL       PRIMARY KEY,
    warehouse_transfer_id   BIGINT          NOT NULL,
    product_id              INTEGER         NOT NULL,
    batch_number            VARCHAR(50),
    quantity                INTEGER         NOT NULL,
    CONSTRAINT fk_ti_warehouse_transfer
        FOREIGN KEY (warehouse_transfer_id) REFERENCES warehouse_transfer(id) ON DELETE CASCADE,
    CONSTRAINT fk_ti_product
        FOREIGN KEY (product_id) REFERENCES products(product_id) ON DELETE RESTRICT
);

CREATE INDEX IF NOT EXISTS idx_ti_warehouse_transfer ON transfer_item(warehouse_transfer_id);
CREATE INDEX IF NOT EXISTS idx_ti_product            ON transfer_item(product_id);

-- 4. stock_transfer  (simplified transfer quantity record)
CREATE TABLE IF NOT EXISTS stock_transfer (
    id                       BIGSERIAL       PRIMARY KEY,
    source_warehouse_id      BIGINT          NOT NULL,
    destination_warehouse_id BIGINT          NOT NULL,
    transfer_date            DATE            NOT NULL DEFAULT CURRENT_DATE,
    quantity_transferred     INTEGER         NOT NULL DEFAULT 0,
    CONSTRAINT fk_st_source_warehouse
        FOREIGN KEY (source_warehouse_id) REFERENCES warehouse(id) ON DELETE RESTRICT,
    CONSTRAINT fk_st_dest_warehouse
        FOREIGN KEY (destination_warehouse_id) REFERENCES warehouse(id) ON DELETE RESTRICT
);

-- 5. movement  (product-level movement between warehouses)
CREATE TABLE IF NOT EXISTS movement (
    id                       BIGSERIAL       PRIMARY KEY,
    source_warehouse_id      BIGINT,
    destination_warehouse_id BIGINT,
    product_id               INTEGER         NOT NULL,
    quantity_moved           INTEGER         NOT NULL,
    movement_date            TIMESTAMP       NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_mv_source_warehouse
        FOREIGN KEY (source_warehouse_id) REFERENCES warehouse(id) ON DELETE SET NULL,
    CONSTRAINT fk_mv_dest_warehouse
        FOREIGN KEY (destination_warehouse_id) REFERENCES warehouse(id) ON DELETE SET NULL,
    CONSTRAINT fk_mv_product
        FOREIGN KEY (product_id) REFERENCES products(product_id) ON DELETE RESTRICT
);

CREATE INDEX IF NOT EXISTS idx_mv_product            ON movement(product_id);
CREATE INDEX IF NOT EXISTS idx_mv_source_warehouse   ON movement(source_warehouse_id);
CREATE INDEX IF NOT EXISTS idx_mv_dest_warehouse     ON movement(destination_warehouse_id);

-- 6. reorder_level  (one threshold per product — UNIQUE)
CREATE TABLE IF NOT EXISTS reorder_level (
    id                  BIGSERIAL       PRIMARY KEY,
    product_id          INTEGER         NOT NULL,
    reorder_threshold   INTEGER         NOT NULL,
    CONSTRAINT fk_rl_product
        FOREIGN KEY (product_id) REFERENCES products(product_id) ON DELETE CASCADE,
    CONSTRAINT uq_rl_product UNIQUE (product_id)
);
