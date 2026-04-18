-- =====================================================================
-- V1__baseline_schema.sql
-- =====================================================================
-- Single source of truth for the Pharmacy ERP schema.
-- Generated from the JPA @Entity classes in:
--   * modules/backend/shared/src/main/java/com/erp/shared/entity
--   * modules/backend/erp-backend/src/main/java/com/erp/**/entity (and /domain)
--
-- Dialect: PostgreSQL (see application.yml -> org.postgresql.Driver).
-- This file is idempotent: every object uses IF NOT EXISTS / DO $$ guards
-- so a fresh `flyway migrate` on an empty database succeeds cleanly.
-- =====================================================================


-- ---------------------------------------------------------------------
-- 0. Custom PostgreSQL ENUM types
-- ---------------------------------------------------------------------
--  * generic_status_t          -> PurchaseOrderStatusConverter / RFQStatusConverter / WarehouseRequest.status
--  * supplier_active_status_t  -> Supplier.activeStatus (@JdbcTypeCode(NAMED_ENUM))
-- ---------------------------------------------------------------------

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'generic_status_t') THEN
        CREATE TYPE generic_status_t AS ENUM (
            'DRAFT', 'OPEN', 'APPROVED', 'REJECTED', 'CLOSED', 'CANCELLED'
        );
    END IF;

    IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'supplier_active_status_t') THEN
        CREATE TYPE supplier_active_status_t AS ENUM (
            'ACTIVE', 'INACTIVE'
        );
    END IF;
END $$;


-- =====================================================================
-- 1. CORE / SHARED TABLES
-- =====================================================================

-- ---- roles ----------------------------------------------------------
CREATE TABLE IF NOT EXISTS roles (
    role_id    SERIAL        PRIMARY KEY,
    role_name  VARCHAR(255)  NOT NULL UNIQUE
);

-- ---- users ----------------------------------------------------------
CREATE TABLE IF NOT EXISTS users (
    user_id        BIGSERIAL     PRIMARY KEY,
    user_name      VARCHAR(100)  NOT NULL UNIQUE,
    password_hash  VARCHAR(255)  NOT NULL,
    full_name      VARCHAR(200),
    email          VARCHAR(255)  UNIQUE,
    phone          VARCHAR(30),
    role_id        INTEGER,
    location_id    INTEGER,
    status         VARCHAR(20)   NOT NULL DEFAULT 'ACTIVE',
    created_at     TIMESTAMP     NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_users_role
        FOREIGN KEY (role_id) REFERENCES roles(role_id) ON DELETE SET NULL,
    CONSTRAINT chk_users_status
        CHECK (status IN ('ACTIVE', 'INACTIVE', 'SUSPENDED'))
);

CREATE INDEX IF NOT EXISTS idx_users_role     ON users(role_id);
CREATE INDEX IF NOT EXISTS idx_users_location ON users(location_id);
CREATE INDEX IF NOT EXISTS idx_users_status   ON users(status);

-- ---- location (hierarchical) ---------------------------------------
CREATE TABLE IF NOT EXISTS location (
    location_id        SERIAL        PRIMARY KEY,
    location_name      VARCHAR(50)   NOT NULL,
    location_type      VARCHAR(20)   NOT NULL,
    parent_location_id INTEGER,
    is_direct_to_main  BOOLEAN,
    address            VARCHAR(255),
    status             VARCHAR(20)   DEFAULT 'ACTIVE',
    CONSTRAINT fk_location_parent
        FOREIGN KEY (parent_location_id) REFERENCES location(location_id) ON DELETE SET NULL,
    CONSTRAINT chk_location_type
        CHECK (location_type IN ('warehouse', 'branch', 'supplier', 'hub', 'other',
                                 'WAREHOUSE', 'BRANCH', 'PHARMACY', 'STORE', 'ZONE', 'SECTION')),
    CONSTRAINT chk_location_status
        CHECK (status IN ('ACTIVE', 'INACTIVE', 'MAINTENANCE', 'CLOSED'))
);

CREATE INDEX IF NOT EXISTS idx_location_parent ON location(parent_location_id);
CREATE INDEX IF NOT EXISTS idx_location_type   ON location(location_type);

-- Late-bound FK: users.location_id -> location.location_id
ALTER TABLE users
    DROP CONSTRAINT IF EXISTS fk_users_location;
ALTER TABLE users
    ADD  CONSTRAINT fk_users_location
         FOREIGN KEY (location_id) REFERENCES location(location_id) ON DELETE SET NULL;

-- ---- supplier -------------------------------------------------------
CREATE TABLE IF NOT EXISTS supplier (
    supplier_id     BIGSERIAL    PRIMARY KEY,
    supplier_name   VARCHAR(30)  NOT NULL,
    supplier_phone  VARCHAR(30),
    supplier_email  VARCHAR(30),
    country         VARCHAR(30),
    rating          NUMERIC(38,2),
    currency        VARCHAR(30),
    active_status   supplier_active_status_t NOT NULL DEFAULT 'ACTIVE',
    CONSTRAINT uq_supplier_name UNIQUE (supplier_name)
);

CREATE INDEX IF NOT EXISTS idx_supplier_status ON supplier(active_status);
CREATE INDEX IF NOT EXISTS idx_supplier_email  ON supplier(supplier_email);

-- ---- categories -----------------------------------------------------
CREATE TABLE IF NOT EXISTS categories (
    cat_id       SERIAL        PRIMARY KEY,
    name         VARCHAR(100)  NOT NULL,
    description  TEXT
);

-- ---- measurement_units ---------------------------------------------
CREATE TABLE IF NOT EXISTS measurement_units (
    m_id          SERIAL        PRIMARY KEY,
    name          VARCHAR(30)   NOT NULL,
    is_base_unit  BOOLEAN,
    con_fact      INTEGER,
    description   TEXT,
    sympol        VARCHAR(255)
);

-- ---- products -------------------------------------------------------
-- NOTE: Inventory's Product entity is the superset; shared's Product is a
-- read-only view of the same table with a subset of columns.
CREATE TABLE IF NOT EXISTS products (
    product_id            SERIAL        PRIMARY KEY,
    name                  VARCHAR(200)  NOT NULL,
    barcode               VARCHAR(130),
    sku                   VARCHAR(64),
    scientific_name       VARCHAR(100),
    description           TEXT,
    cost                  INTEGER,
    selling_price         INTEGER,
    is_drug               BOOLEAN,
    controlled_substance  BOOLEAN,
    safety_stock_min      INTEGER,
    reorder_quantity      INTEGER,
    preferred_supplier_id INTEGER,
    measurement_unit_id   INTEGER,
    manufacturer          VARCHAR(255),   -- retained for legacy seed scripts
    concentration         VARCHAR(50),    -- retained for legacy seed scripts
    CONSTRAINT fk_products_measurement_unit
        FOREIGN KEY (measurement_unit_id) REFERENCES measurement_units(m_id) ON DELETE SET NULL,
    CONSTRAINT fk_products_preferred_supplier
        FOREIGN KEY (preferred_supplier_id) REFERENCES supplier(supplier_id) ON DELETE SET NULL
);

CREATE INDEX IF NOT EXISTS idx_products_barcode ON products(barcode);
CREATE INDEX IF NOT EXISTS idx_products_sku     ON products(sku);
CREATE INDEX IF NOT EXISTS idx_products_name    ON products(name);

-- ---- product_category (@ManyToMany join) ---------------------------
CREATE TABLE IF NOT EXISTS product_category (
    product_id  INTEGER NOT NULL,
    category_id INTEGER NOT NULL,
    PRIMARY KEY (product_id, category_id),
    CONSTRAINT fk_pc_product
        FOREIGN KEY (product_id)  REFERENCES products(product_id) ON DELETE CASCADE,
    CONSTRAINT fk_pc_category
        FOREIGN KEY (category_id) REFERENCES categories(cat_id)   ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_pc_product  ON product_category(product_id);
CREATE INDEX IF NOT EXISTS idx_pc_category ON product_category(category_id);

-- ---- ingredients ----------------------------------------------------
CREATE TABLE IF NOT EXISTS ingredients (
    id           SERIAL       PRIMARY KEY,
    name         VARCHAR(30)  NOT NULL,
    description  TEXT,
    is_active    BOOLEAN
);

-- ---- products_ingredients ------------------------------------------
CREATE TABLE IF NOT EXISTS products_ingredients (
    id            SERIAL  PRIMARY KEY,
    product_id    INTEGER NOT NULL,
    ingredient_id INTEGER NOT NULL,
    amount        INTEGER,
    CONSTRAINT fk_pi_product
        FOREIGN KEY (product_id)    REFERENCES products(product_id)    ON DELETE CASCADE,
    CONSTRAINT fk_pi_ingredient
        FOREIGN KEY (ingredient_id) REFERENCES ingredients(id)         ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_pi_product    ON products_ingredients(product_id);
CREATE INDEX IF NOT EXISTS idx_pi_ingredient ON products_ingredients(ingredient_id);


-- =====================================================================
-- 2. INVENTORY MODULE
-- =====================================================================

-- ---- shelves --------------------------------------------------------
CREATE TABLE IF NOT EXISTS shelves (
    shelf_id         SERIAL       PRIMARY KEY,
    location_id      INTEGER      NOT NULL,
    on_hand_qty      INTEGER,
    dispatch_method  VARCHAR(255),
    CONSTRAINT fk_shelves_location
        FOREIGN KEY (location_id) REFERENCES location(location_id) ON DELETE RESTRICT
);

CREATE INDEX IF NOT EXISTS idx_shelves_location ON shelves(location_id);

-- ---- batches --------------------------------------------------------
CREATE TABLE IF NOT EXISTS batches (
    batch_id          SERIAL       PRIMARY KEY,
    product_id        INTEGER      NOT NULL,
    location_id       INTEGER      NOT NULL,
    stock_type        VARCHAR(20),
    quantity          INTEGER,
    batch_number      VARCHAR(50),
    cost              INTEGER,
    supplier_id       INTEGER,
    manufacturing_date DATE,
    expiry_date        DATE,
    receiving_date     DATE,
    alert_date         DATE,
    clearance_date     DATE,
    clearance_reason   VARCHAR(500),
    parent_batch_id    INTEGER,
    CONSTRAINT fk_batches_product
        FOREIGN KEY (product_id)      REFERENCES products(product_id)  ON DELETE RESTRICT,
    CONSTRAINT fk_batches_location
        FOREIGN KEY (location_id)     REFERENCES location(location_id) ON DELETE RESTRICT,
    CONSTRAINT fk_batches_parent
        FOREIGN KEY (parent_batch_id) REFERENCES batches(batch_id)     ON DELETE SET NULL,
    CONSTRAINT chk_batches_stock_type
        CHECK (stock_type IS NULL OR stock_type IN
               ('available', 'reserved', 'damaged', 'quarantine', 'expired',
                'AVAILABLE', 'SELLABLE', 'DAMAGED', 'EXPIRED', 'QUARANTINE'))
);

CREATE INDEX IF NOT EXISTS idx_batches_product  ON batches(product_id);
CREATE INDEX IF NOT EXISTS idx_batches_location ON batches(location_id);
CREATE INDEX IF NOT EXISTS idx_batches_expiry   ON batches(expiry_date);

-- ---- batches_shelves (BatchShelfAllocation) ------------------------
CREATE TABLE IF NOT EXISTS batches_shelves (
    id         SERIAL  PRIMARY KEY,
    batch_id   INTEGER NOT NULL,
    shelf_id   INTEGER NOT NULL,
    quantity   INTEGER,
    threshold  INTEGER,
    CONSTRAINT fk_bs_batch
        FOREIGN KEY (batch_id) REFERENCES batches(batch_id)  ON DELETE CASCADE,
    CONSTRAINT fk_bs_shelf
        FOREIGN KEY (shelf_id) REFERENCES shelves(shelf_id)  ON DELETE RESTRICT
);

CREATE INDEX IF NOT EXISTS idx_bs_batch ON batches_shelves(batch_id);
CREATE INDEX IF NOT EXISTS idx_bs_shelf ON batches_shelves(shelf_id);

-- ---- location_stock_level (StockLevel) -----------------------------
CREATE TABLE IF NOT EXISTS location_stock_level (
    id                 SERIAL       PRIMARY KEY,
    product_id         INTEGER      NOT NULL,
    location_id        INTEGER      NOT NULL,
    stock_type         VARCHAR(13),
    on_hand_quantity   INTEGER,
    dispatch_method    VARCHAR(50),
    CONSTRAINT fk_lsl_product
        FOREIGN KEY (product_id)  REFERENCES products(product_id)  ON DELETE CASCADE,
    CONSTRAINT fk_lsl_location
        FOREIGN KEY (location_id) REFERENCES location(location_id) ON DELETE CASCADE,
    CONSTRAINT uq_lsl_product_location UNIQUE (product_id, location_id, stock_type)
);

CREATE INDEX IF NOT EXISTS idx_lsl_product  ON location_stock_level(product_id);
CREATE INDEX IF NOT EXISTS idx_lsl_location ON location_stock_level(location_id);

-- ---- stock_level_transaction ---------------------------------------
CREATE TABLE IF NOT EXISTS stock_level_transaction (
    id                BIGSERIAL    PRIMARY KEY,
    stock_level_id    INTEGER      NOT NULL,
    operation_type    VARCHAR(20)  NOT NULL,
    quantity_before   INTEGER,
    quantity_after    INTEGER,
    user_identifier   VARCHAR(255),
    created_at        TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_slt_stock_level ON stock_level_transaction(stock_level_id);
CREATE INDEX IF NOT EXISTS idx_slt_created_at  ON stock_level_transaction(created_at);

-- ---- batch_transaction_log -----------------------------------------
CREATE TABLE IF NOT EXISTS batch_transaction_log (
    id                     BIGSERIAL    PRIMARY KEY,
    batch_id               INTEGER      NOT NULL,
    operation_type         VARCHAR(20)  NOT NULL,
    quantity_before        INTEGER,
    quantity_after         INTEGER,
    quantity_delta         INTEGER,
    financial_loss_cents   BIGINT,
    user_identifier        VARCHAR(255),
    created_at             TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_btl_batch      ON batch_transaction_log(batch_id);
CREATE INDEX IF NOT EXISTS idx_btl_created_at ON batch_transaction_log(created_at);

-- ---- product_audit_log ---------------------------------------------
CREATE TABLE IF NOT EXISTS product_audit_log (
    id               BIGSERIAL    PRIMARY KEY,
    product_id       INTEGER      NOT NULL,
    user_id          INTEGER,
    user_identifier  VARCHAR(255),
    action           VARCHAR(20)  NOT NULL,
    old_values       TEXT,
    new_values       TEXT,
    created_at       TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_pal_product    ON product_audit_log(product_id);
CREATE INDEX IF NOT EXISTS idx_pal_created_at ON product_audit_log(created_at);

-- ---- inventory_alert -----------------------------------------------
CREATE TABLE IF NOT EXISTS inventory_alert (
    id          BIGSERIAL    PRIMARY KEY,
    alert_type  VARCHAR(30)  NOT NULL,
    product_id  INTEGER,
    batch_id    INTEGER,
    message     VARCHAR(500) NOT NULL,
    read_flag   BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_ia_product    ON inventory_alert(product_id);
CREATE INDEX IF NOT EXISTS idx_ia_batch      ON inventory_alert(batch_id);
CREATE INDEX IF NOT EXISTS idx_ia_read       ON inventory_alert(read_flag);
CREATE INDEX IF NOT EXISTS idx_ia_created_at ON inventory_alert(created_at);


-- =====================================================================
-- 3. WAREHOUSE MODULE
-- =====================================================================

-- ---- warehouse ------------------------------------------------------
CREATE TABLE IF NOT EXISTS warehouse (
    id           BIGSERIAL    PRIMARY KEY,
    name         VARCHAR(100) NOT NULL UNIQUE,
    location     VARCHAR(255),
    capacity     INTEGER,
    location_id  INTEGER,
    CONSTRAINT fk_warehouse_location
        FOREIGN KEY (location_id) REFERENCES location(location_id) ON DELETE SET NULL
);

CREATE INDEX IF NOT EXISTS idx_warehouse_location ON warehouse(location_id);

-- ---- warehouse_transfer + transfer_item ----------------------------
CREATE TABLE IF NOT EXISTS warehouse_transfer (
    id                       BIGSERIAL    PRIMARY KEY,
    source_warehouse_id      BIGINT       NOT NULL,
    destination_warehouse_id BIGINT       NOT NULL,
    transfer_date            DATE         NOT NULL DEFAULT CURRENT_DATE,
    total_quantity           INTEGER      NOT NULL DEFAULT 0,
    status                   VARCHAR(30)  NOT NULL DEFAULT 'PENDING',
    CONSTRAINT fk_wt_source_warehouse
        FOREIGN KEY (source_warehouse_id)      REFERENCES warehouse(id) ON DELETE RESTRICT,
    CONSTRAINT fk_wt_dest_warehouse
        FOREIGN KEY (destination_warehouse_id) REFERENCES warehouse(id) ON DELETE RESTRICT,
    CONSTRAINT chk_wt_status
        CHECK (status IN ('PENDING', 'IN_TRANSIT', 'COMPLETED', 'CANCELLED'))
);

CREATE INDEX IF NOT EXISTS idx_wt_source_warehouse ON warehouse_transfer(source_warehouse_id);
CREATE INDEX IF NOT EXISTS idx_wt_dest_warehouse   ON warehouse_transfer(destination_warehouse_id);
CREATE INDEX IF NOT EXISTS idx_wt_status           ON warehouse_transfer(status);

CREATE TABLE IF NOT EXISTS transfer_item (
    id                    BIGSERIAL   PRIMARY KEY,
    warehouse_transfer_id BIGINT      NOT NULL,
    product_id            INTEGER     NOT NULL,
    batch_number          VARCHAR(50),
    quantity              INTEGER     NOT NULL,
    CONSTRAINT fk_ti_warehouse_transfer
        FOREIGN KEY (warehouse_transfer_id) REFERENCES warehouse_transfer(id) ON DELETE CASCADE,
    CONSTRAINT fk_ti_product
        FOREIGN KEY (product_id) REFERENCES products(product_id) ON DELETE RESTRICT
);

CREATE INDEX IF NOT EXISTS idx_ti_warehouse_transfer ON transfer_item(warehouse_transfer_id);
CREATE INDEX IF NOT EXISTS idx_ti_product            ON transfer_item(product_id);

-- ---- stock_transfer -------------------------------------------------
CREATE TABLE IF NOT EXISTS stock_transfer (
    id                       BIGSERIAL PRIMARY KEY,
    source_warehouse_id      BIGINT    NOT NULL,
    destination_warehouse_id BIGINT    NOT NULL,
    transfer_date            DATE      NOT NULL DEFAULT CURRENT_DATE,
    quantity_transferred     INTEGER   NOT NULL DEFAULT 0,
    CONSTRAINT fk_st_source_warehouse
        FOREIGN KEY (source_warehouse_id)      REFERENCES warehouse(id) ON DELETE RESTRICT,
    CONSTRAINT fk_st_dest_warehouse
        FOREIGN KEY (destination_warehouse_id) REFERENCES warehouse(id) ON DELETE RESTRICT
);

-- ---- movement -------------------------------------------------------
CREATE TABLE IF NOT EXISTS movement (
    id                       BIGSERIAL  PRIMARY KEY,
    source_warehouse_id      BIGINT,
    destination_warehouse_id BIGINT,
    product_id               INTEGER    NOT NULL,
    quantity_moved           INTEGER    NOT NULL,
    movement_date            TIMESTAMP  NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_mv_source_warehouse
        FOREIGN KEY (source_warehouse_id)      REFERENCES warehouse(id) ON DELETE SET NULL,
    CONSTRAINT fk_mv_dest_warehouse
        FOREIGN KEY (destination_warehouse_id) REFERENCES warehouse(id) ON DELETE SET NULL,
    CONSTRAINT fk_mv_product
        FOREIGN KEY (product_id) REFERENCES products(product_id) ON DELETE RESTRICT
);

CREATE INDEX IF NOT EXISTS idx_mv_product          ON movement(product_id);
CREATE INDEX IF NOT EXISTS idx_mv_source_warehouse ON movement(source_warehouse_id);
CREATE INDEX IF NOT EXISTS idx_mv_dest_warehouse   ON movement(destination_warehouse_id);

-- ---- reorder_level (one threshold per product) ---------------------
CREATE TABLE IF NOT EXISTS reorder_level (
    id                 BIGSERIAL PRIMARY KEY,
    product_id         INTEGER   NOT NULL,
    reorder_threshold  INTEGER   NOT NULL,
    CONSTRAINT fk_rl_product
        FOREIGN KEY (product_id) REFERENCES products(product_id) ON DELETE CASCADE,
    CONSTRAINT uq_rl_product UNIQUE (product_id)
);

-- ---- inventory_node + node_stock + stock_request -------------------
CREATE TABLE IF NOT EXISTS inventory_node (
    id           BIGSERIAL    PRIMARY KEY,
    name         VARCHAR(150) NOT NULL UNIQUE,
    warehouse_id BIGINT       NOT NULL,
    location     VARCHAR(255),
    active       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at   TIMESTAMP    NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_in_warehouse
        FOREIGN KEY (warehouse_id) REFERENCES warehouse(id) ON DELETE RESTRICT
);

CREATE INDEX IF NOT EXISTS idx_in_warehouse ON inventory_node(warehouse_id);

CREATE TABLE IF NOT EXISTS node_stock (
    id                  BIGSERIAL PRIMARY KEY,
    node_id             BIGINT    NOT NULL,
    product_id          INTEGER   NOT NULL,
    available_quantity  INTEGER   NOT NULL DEFAULT 0 CHECK (available_quantity >= 0),
    CONSTRAINT fk_ns_node
        FOREIGN KEY (node_id)    REFERENCES inventory_node(id)  ON DELETE CASCADE,
    CONSTRAINT fk_ns_product
        FOREIGN KEY (product_id) REFERENCES products(product_id) ON DELETE RESTRICT,
    CONSTRAINT uq_node_product UNIQUE (node_id, product_id)
);

CREATE INDEX IF NOT EXISTS idx_ns_node    ON node_stock(node_id);
CREATE INDEX IF NOT EXISTS idx_ns_product ON node_stock(product_id);

CREATE TABLE IF NOT EXISTS stock_request (
    id                  BIGSERIAL   PRIMARY KEY,
    node_id             BIGINT      NOT NULL,
    product_id          INTEGER     NOT NULL,
    requested_quantity  INTEGER     NOT NULL CHECK (requested_quantity > 0),
    status              VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    source_description  VARCHAR(255),
    created_at          TIMESTAMP   NOT NULL DEFAULT NOW(),
    resolved_at         TIMESTAMP,
    CONSTRAINT fk_sr_node
        FOREIGN KEY (node_id)    REFERENCES inventory_node(id)  ON DELETE CASCADE,
    CONSTRAINT fk_sr_product
        FOREIGN KEY (product_id) REFERENCES products(product_id) ON DELETE RESTRICT,
    CONSTRAINT chk_sr_status
        CHECK (status IN ('PENDING', 'FULFILLED', 'REDIRECTED', 'ESCALATED'))
);

CREATE INDEX IF NOT EXISTS idx_sr_node   ON stock_request(node_id);
CREATE INDEX IF NOT EXISTS idx_sr_status ON stock_request(status);


-- =====================================================================
-- 4. PURCHASES MODULE
-- =====================================================================

-- ---- purchase_order -------------------------------------------------
CREATE TABLE IF NOT EXISTS purchase_order (
    po_id          BIGSERIAL    PRIMARY KEY,
    po_number      VARCHAR(255),
    order_date     DATE,
    expected_date  DATE,
    supplier_id    INTEGER,
    requested_by   INTEGER,
    status         generic_status_t,
    total_amount   INTEGER,
    rfq_id         BIGINT,
    CONSTRAINT fk_po_supplier
        FOREIGN KEY (supplier_id)  REFERENCES supplier(supplier_id) ON DELETE SET NULL,
    CONSTRAINT fk_po_requested_by
        FOREIGN KEY (requested_by) REFERENCES users(user_id)        ON DELETE SET NULL
);

CREATE INDEX IF NOT EXISTS idx_po_supplier ON purchase_order(supplier_id);
CREATE INDEX IF NOT EXISTS idx_po_status   ON purchase_order(status);
CREATE INDEX IF NOT EXISTS idx_po_rfq      ON purchase_order(rfq_id);

-- ---- "PO_items" (quoted identifier - matches @Table(name = "\"PO_items\"")) ----
CREATE TABLE IF NOT EXISTS "PO_items" (
    line_id     BIGSERIAL     PRIMARY KEY,
    po_id       BIGINT        NOT NULL,
    prod_id     INTEGER       NOT NULL,
    unit_price  INTEGER,
    qty_orderd  INTEGER,
    discount    NUMERIC(10,2),
    CONSTRAINT fk_poi_po
        FOREIGN KEY (po_id)   REFERENCES purchase_order(po_id)  ON DELETE CASCADE,
    CONSTRAINT fk_poi_product
        FOREIGN KEY (prod_id) REFERENCES products(product_id)   ON DELETE RESTRICT
);

CREATE INDEX IF NOT EXISTS idx_poi_po      ON "PO_items"(po_id);
CREATE INDEX IF NOT EXISTS idx_poi_product ON "PO_items"(prod_id);

-- ---- request_for_quotation (RFQ) + items ---------------------------
CREATE TABLE IF NOT EXISTS request_for_quotation (
    rfq_id        BIGSERIAL  PRIMARY KEY,
    user_id       BIGINT,
    created_date  DATE,
    status        generic_status_t NOT NULL DEFAULT 'DRAFT',
    CONSTRAINT fk_rfq_user
        FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE SET NULL
);

CREATE INDEX IF NOT EXISTS idx_rfq_user   ON request_for_quotation(user_id);
CREATE INDEX IF NOT EXISTS idx_rfq_status ON request_for_quotation(status);

-- Late-bind PO -> RFQ
ALTER TABLE purchase_order
    DROP CONSTRAINT IF EXISTS fk_po_rfq;
ALTER TABLE purchase_order
    ADD  CONSTRAINT fk_po_rfq
         FOREIGN KEY (rfq_id) REFERENCES request_for_quotation(rfq_id) ON DELETE SET NULL;

CREATE TABLE IF NOT EXISTS rfq_items (
    rfq_item_id  BIGSERIAL PRIMARY KEY,
    rfq_id       BIGINT    NOT NULL,
    product_id   INTEGER,
    qty          INTEGER,
    CONSTRAINT fk_rfqi_rfq
        FOREIGN KEY (rfq_id)     REFERENCES request_for_quotation(rfq_id) ON DELETE CASCADE,
    CONSTRAINT fk_rfqi_product
        FOREIGN KEY (product_id) REFERENCES products(product_id)          ON DELETE SET NULL
);

CREATE INDEX IF NOT EXISTS idx_rfqi_rfq     ON rfq_items(rfq_id);
CREATE INDEX IF NOT EXISTS idx_rfqi_product ON rfq_items(product_id);

-- ---- rfq_quotation + rfq_quotation_item ----------------------------
CREATE TABLE IF NOT EXISTS rfq_quotation (
    quotation_id             BIGSERIAL    PRIMARY KEY,
    rfq_id                   BIGINT       NOT NULL,
    supplier_id              INTEGER,
    supplier_name            VARCHAR(255),
    rfq_number               VARCHAR(100),
    quotation_date           DATE,
    currency                 VARCHAR(10),
    subtotal                 NUMERIC(19,2),
    tax                      NUMERIC(19,2),
    grand_total              NUMERIC(19,2),
    delivery_lead_time_days  INTEGER,
    CONSTRAINT fk_rq_rfq
        FOREIGN KEY (rfq_id) REFERENCES request_for_quotation(rfq_id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_rq_rfq      ON rfq_quotation(rfq_id);
CREATE INDEX IF NOT EXISTS idx_rq_supplier ON rfq_quotation(supplier_id);

CREATE TABLE IF NOT EXISTS rfq_quotation_item (
    quotation_item_id BIGSERIAL     PRIMARY KEY,
    quotation_id      BIGINT        NOT NULL,
    product_name      VARCHAR(255),
    product_id        INTEGER,
    quantity          INTEGER,
    unit_price        NUMERIC(19,2),
    total_price       NUMERIC(19,2),
    CONSTRAINT fk_rqi_quotation
        FOREIGN KEY (quotation_id) REFERENCES rfq_quotation(quotation_id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_rqi_quotation ON rfq_quotation_item(quotation_id);
CREATE INDEX IF NOT EXISTS idx_rqi_product   ON rfq_quotation_item(product_id);

-- ---- replenishment_request (WarehouseRequest) ----------------------
CREATE TABLE IF NOT EXISTS replenishment_request (
    rep_id          BIGSERIAL PRIMARY KEY,
    req_loc_id      INTEGER,
    supplier_id     INTEGER,
    product_id      INTEGER,
    status          generic_status_t NOT NULL DEFAULT 'OPEN',
    requested_qty   INTEGER,
    requested_date  DATE,
    CONSTRAINT fk_rr_location
        FOREIGN KEY (req_loc_id)  REFERENCES location(location_id) ON DELETE SET NULL,
    CONSTRAINT fk_rr_supplier
        FOREIGN KEY (supplier_id) REFERENCES supplier(supplier_id) ON DELETE SET NULL,
    CONSTRAINT fk_rr_product
        FOREIGN KEY (product_id)  REFERENCES products(product_id)  ON DELETE SET NULL
);

CREATE INDEX IF NOT EXISTS idx_rr_location ON replenishment_request(req_loc_id);
CREATE INDEX IF NOT EXISTS idx_rr_supplier ON replenishment_request(supplier_id);
CREATE INDEX IF NOT EXISTS idx_rr_status   ON replenishment_request(status);


-- =====================================================================
-- 5. POS / SALES MODULE
-- =====================================================================

-- ---- sale_transaction -----------------------------------------------
CREATE TABLE IF NOT EXISTS sale_transaction (
    sale_id                BIGSERIAL    PRIMARY KEY,
    location_id            INTEGER      NOT NULL,
    cashier_id             INTEGER,
    payment_method         VARCHAR(20)  NOT NULL,
    status                 VARCHAR(20)  NOT NULL DEFAULT 'COMPLETED',
    total_amount           NUMERIC(12,2) NOT NULL,
    discount               NUMERIC(12,2),
    net_amount             NUMERIC(12,2) NOT NULL,
    transaction_timestamp  TIMESTAMP    NOT NULL DEFAULT NOW(),
    notes                  TEXT,
    CONSTRAINT fk_st_location
        FOREIGN KEY (location_id) REFERENCES location(location_id) ON DELETE RESTRICT,
    CONSTRAINT fk_st_cashier
        FOREIGN KEY (cashier_id)  REFERENCES users(user_id)        ON DELETE SET NULL,
    CONSTRAINT chk_st_status
        CHECK (status IN ('COMPLETED', 'REFUNDED', 'VOIDED')),
    CONSTRAINT chk_st_payment_method
        CHECK (payment_method IN ('CASH', 'CREDIT_CARD', 'DEBIT_CARD', 'INSURANCE', 'MOBILE_PAYMENT'))
);

CREATE INDEX IF NOT EXISTS idx_st_location  ON sale_transaction(location_id);
CREATE INDEX IF NOT EXISTS idx_st_timestamp ON sale_transaction(transaction_timestamp);
CREATE INDEX IF NOT EXISTS idx_st_status    ON sale_transaction(status);

-- ---- sale_transaction_item -----------------------------------------
CREATE TABLE IF NOT EXISTS sale_transaction_item (
    sale_item_id   BIGSERIAL     PRIMARY KEY,
    sale_id        BIGINT        NOT NULL,
    product_id     INTEGER       NOT NULL,
    batch_id       INTEGER,
    quantity_sold  INTEGER       NOT NULL,
    unit_price     NUMERIC(10,2) NOT NULL,
    discount       NUMERIC(10,2),
    line_total     NUMERIC(12,2) NOT NULL,
    CONSTRAINT fk_sti_sale
        FOREIGN KEY (sale_id)    REFERENCES sale_transaction(sale_id) ON DELETE CASCADE,
    CONSTRAINT fk_sti_product
        FOREIGN KEY (product_id) REFERENCES products(product_id)      ON DELETE RESTRICT,
    CONSTRAINT fk_sti_batch
        FOREIGN KEY (batch_id)   REFERENCES batches(batch_id)         ON DELETE SET NULL
);

CREATE INDEX IF NOT EXISTS idx_sti_sale         ON sale_transaction_item(sale_id);
CREATE INDEX IF NOT EXISTS idx_sti_product      ON sale_transaction_item(product_id);
CREATE INDEX IF NOT EXISTS idx_sti_product_sale ON sale_transaction_item(product_id, sale_id);


-- =====================================================================
-- 6. GOODS RECEIPT & INSPECTION MODULE
-- =====================================================================

CREATE TABLE IF NOT EXISTS goods_receipt (
    id                  BIGSERIAL    PRIMARY KEY,
    po_id               BIGINT,
    supplier_id         BIGINT,
    warehouse_id        BIGINT       NOT NULL,
    created_by_user_id  BIGINT,
    status              VARCHAR(30)  NOT NULL DEFAULT 'PENDING',
    received_at         TIMESTAMP    NOT NULL DEFAULT NOW(),
    created_at          TIMESTAMP    NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_gr_po
        FOREIGN KEY (po_id)              REFERENCES purchase_order(po_id) ON DELETE SET NULL,
    CONSTRAINT fk_gr_supplier
        FOREIGN KEY (supplier_id)        REFERENCES supplier(supplier_id) ON DELETE SET NULL,
    CONSTRAINT fk_gr_warehouse
        FOREIGN KEY (warehouse_id)       REFERENCES warehouse(id)         ON DELETE RESTRICT,
    CONSTRAINT fk_gr_created_by
        FOREIGN KEY (created_by_user_id) REFERENCES users(user_id)        ON DELETE SET NULL,
    CONSTRAINT chk_gr_status
        CHECK (status IN ('PENDING', 'BLOCKED', 'RELEASED', 'REJECTED'))
);

CREATE INDEX IF NOT EXISTS idx_gr_warehouse ON goods_receipt(warehouse_id);
CREATE INDEX IF NOT EXISTS idx_gr_po        ON goods_receipt(po_id);
CREATE INDEX IF NOT EXISTS idx_gr_status    ON goods_receipt(status);

CREATE TABLE IF NOT EXISTS goods_receipt_line (
    id                BIGSERIAL   PRIMARY KEY,
    goods_receipt_id  BIGINT      NOT NULL,
    product_id        INTEGER     NOT NULL,
    batch_number      VARCHAR(50),
    expiry_date       DATE,
    ordered_quantity  INTEGER,
    qty_received      INTEGER     NOT NULL,
    CONSTRAINT fk_grl_receipt
        FOREIGN KEY (goods_receipt_id) REFERENCES goods_receipt(id)   ON DELETE CASCADE,
    CONSTRAINT fk_grl_product
        FOREIGN KEY (product_id)       REFERENCES products(product_id) ON DELETE RESTRICT
);

CREATE INDEX IF NOT EXISTS idx_grl_goods_receipt ON goods_receipt_line(goods_receipt_id);
CREATE INDEX IF NOT EXISTS idx_grl_product       ON goods_receipt_line(product_id);

CREATE TABLE IF NOT EXISTS inspection_record (
    id                    BIGSERIAL    PRIMARY KEY,
    goods_receipt_id      BIGINT       NOT NULL,
    inspected_by_user_id  BIGINT,
    status                VARCHAR(30)  NOT NULL DEFAULT 'PENDING',
    inspected_at          TIMESTAMP,
    notes                 TEXT,
    CONSTRAINT fk_ir_goods_receipt
        FOREIGN KEY (goods_receipt_id)     REFERENCES goods_receipt(id) ON DELETE CASCADE,
    CONSTRAINT fk_ir_inspected_by
        FOREIGN KEY (inspected_by_user_id) REFERENCES users(user_id)    ON DELETE SET NULL,
    CONSTRAINT chk_ir_status
        CHECK (status IN ('PENDING', 'PASSED', 'FAILED'))
);

CREATE INDEX IF NOT EXISTS idx_ir_goods_receipt ON inspection_record(goods_receipt_id);
CREATE INDEX IF NOT EXISTS idx_ir_status        ON inspection_record(status);


-- =====================================================================
-- END OF V1 BASELINE
-- =====================================================================
