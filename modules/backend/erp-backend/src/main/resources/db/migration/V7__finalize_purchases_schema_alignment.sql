-- Finalize purchases schema alignment after V4-V6.
--
-- Why this exists:
-- 1) Keeps repository Flyway version in sync with environments already at version 7.
-- 2) Re-asserts critical purchases schema contracts in an idempotent way.
DO $$
BEGIN
    -- RFQ status must stay on generic_status_t
    IF EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = 'public'
          AND table_name = 'request_for_quotation'
          AND column_name = 'status'
          AND udt_name <> 'generic_status_t'
    ) THEN
        RAISE EXCEPTION 'request_for_quotation.status must be generic_status_t';
    END IF;

    -- PO status must stay on generic_status_t
    IF EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = 'public'
          AND table_name = 'purchase_order'
          AND column_name = 'status'
          AND udt_name <> 'generic_status_t'
    ) THEN
        RAISE EXCEPTION 'purchase_order.status must be generic_status_t';
    END IF;

    -- Keep legacy quoted PO_items FKs aligned with current table names
    IF NOT EXISTS (
        SELECT 1
        FROM pg_constraint c
        JOIN pg_class t ON t.oid = c.conrelid
        WHERE t.relname = 'PO_items'
          AND c.conname = 'fk_poi_po'
    ) THEN
        ALTER TABLE "PO_items"
            ADD CONSTRAINT fk_poi_po
            FOREIGN KEY (po_id) REFERENCES purchase_order(po_id) ON DELETE CASCADE;
    END IF;

    IF NOT EXISTS (
        SELECT 1
        FROM pg_constraint c
        JOIN pg_class t ON t.oid = c.conrelid
        WHERE t.relname = 'PO_items'
          AND c.conname = 'fk_poi_product'
    ) THEN
        ALTER TABLE "PO_items"
            ADD CONSTRAINT fk_poi_product
            FOREIGN KEY (prod_id) REFERENCES products(product_id) ON DELETE RESTRICT;
    END IF;
END $$;
