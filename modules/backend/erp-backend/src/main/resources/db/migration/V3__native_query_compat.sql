-- =====================================================================
-- V3__native_query_compat.sql
-- ---------------------------------------------------------------------
-- Some service classes use native JDBC queries that reference
-- case-sensitive, quoted identifiers:
--     "Supplier", "Products", "Supplier_Product"
-- These identifiers do NOT match the actual JPA-owned tables
-- (supplier, products) because PostgreSQL folds unquoted identifiers
-- to lowercase while quoted identifiers are case-sensitive.
--
-- Per project constraints we cannot change the Java source. Instead we
-- provide case-sensitive compatibility objects at the database layer:
--   * "Supplier"         -> view over supplier          (read-only alias)
--   * "Products"         -> view over products          (read-only alias)
--   * "Supplier_Product" -> real relationship table     (never existed
--                           in the new baseline but is referenced by
--                           LowStockServiceImpl)
--
-- All statements are idempotent so the migration is safe to re-run
-- in environments that already have partial objects.
-- =====================================================================

-- ---------------------------------------------------------------------
-- 1. Case-sensitive alias view for supplier
-- ---------------------------------------------------------------------
CREATE OR REPLACE VIEW "Supplier" AS
SELECT
    supplier_id,
    supplier_name,
    supplier_phone,
    supplier_email,
    country,
    rating,
    currency,
    active_status
FROM supplier;

COMMENT ON VIEW "Supplier"
    IS 'Case-sensitive alias of supplier for legacy native queries.';

-- ---------------------------------------------------------------------
-- 2. Case-sensitive alias view for products
-- ---------------------------------------------------------------------
CREATE OR REPLACE VIEW "Products" AS
SELECT
    product_id,
    name,
    barcode,
    sku,
    scientific_name,
    description,
    cost,
    selling_price,
    is_drug,
    controlled_substance,
    safety_stock_min,
    reorder_quantity,
    preferred_supplier_id,
    measurement_unit_id,
    manufacturer,
    concentration
FROM products;

COMMENT ON VIEW "Products"
    IS 'Case-sensitive alias of products for legacy native queries.';

-- ---------------------------------------------------------------------
-- 3. Supplier_Product relationship table
--    Referenced by inventory.LowStockServiceImpl but not backed by any
--    JPA entity in the current code base. Kept as a real table so it
--    can be populated by seed scripts or future entities without
--    touching existing migrations.
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS "Supplier_Product" (
    supplier_id   INTEGER     NOT NULL,
    product_id    INTEGER     NOT NULL,
    supplier_sku  VARCHAR(64),
    unit_cost     NUMERIC(12, 2),
    lead_time_days INTEGER,
    is_preferred  BOOLEAN     NOT NULL DEFAULT FALSE,
    created_at    TIMESTAMP   NOT NULL DEFAULT NOW(),
    CONSTRAINT pk_supplier_product PRIMARY KEY (supplier_id, product_id),
    CONSTRAINT fk_supplier_product_supplier
        FOREIGN KEY (supplier_id) REFERENCES supplier(supplier_id) ON DELETE CASCADE,
    CONSTRAINT fk_supplier_product_product
        FOREIGN KEY (product_id)  REFERENCES products(product_id)  ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_supplier_product_product
    ON "Supplier_Product"(product_id);

CREATE INDEX IF NOT EXISTS idx_supplier_product_supplier
    ON "Supplier_Product"(supplier_id);

COMMENT ON TABLE "Supplier_Product"
    IS 'Supplier <-> product relationship used by low-stock native queries.';
