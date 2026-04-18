-- Align legacy "PO_items" foreign keys with current lowercase purchases schema
DO $$
BEGIN
    -- Repoint PO FK from legacy "PurchaseOrder" table to purchase_order
    IF EXISTS (
        SELECT 1
        FROM pg_constraint c
        JOIN pg_class t ON t.oid = c.conrelid
        WHERE t.relname = 'PO_items'
          AND c.conname = 'fk_po_items_po'
    ) THEN
        ALTER TABLE "PO_items" DROP CONSTRAINT fk_po_items_po;
    END IF;

    -- Ensure compatible type with purchase_order.po_id (BIGINT)
    ALTER TABLE "PO_items"
        ALTER COLUMN po_id TYPE BIGINT USING po_id::bigint;

    -- Add current FK only if missing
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

    -- Repoint product FK from legacy "Products" table to products
    IF EXISTS (
        SELECT 1
        FROM pg_constraint c
        JOIN pg_class t ON t.oid = c.conrelid
        WHERE t.relname = 'PO_items'
          AND c.conname = 'fk_po_items_product'
    ) THEN
        ALTER TABLE "PO_items" DROP CONSTRAINT fk_po_items_product;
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
