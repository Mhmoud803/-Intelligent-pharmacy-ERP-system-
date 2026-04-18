-- Align purchase_order.status with generic_status_t used by backend converters/services
-- Handles legacy schemas where purchase_order.status is VARCHAR with old check constraint
DO $$
BEGIN
    -- Drop legacy check constraint if present (varchar status era)
    IF EXISTS (
        SELECT 1
        FROM pg_constraint c
        JOIN pg_class t ON t.oid = c.conrelid
        WHERE t.relname = 'purchase_order'
          AND c.conname = 'purchase_order_status_check'
    ) THEN
        ALTER TABLE purchase_order
            DROP CONSTRAINT purchase_order_status_check;
    END IF;

    -- Ensure no null status before conversion/not-null
    UPDATE purchase_order
    SET status = 'DRAFT'
    WHERE status IS NULL;

    -- Convert to generic_status_t only when not already using it
    IF EXISTS (
        SELECT 1
        FROM information_schema.columns c
        WHERE c.table_schema = 'public'
          AND c.table_name = 'purchase_order'
          AND c.column_name = 'status'
          AND (c.data_type <> 'USER-DEFINED' OR c.udt_name <> 'generic_status_t')
    ) THEN
        ALTER TABLE purchase_order
            ALTER COLUMN status TYPE generic_status_t
            USING (
                CASE UPPER(status::text)
                    WHEN 'PENDING' THEN 'DRAFT'::generic_status_t
                    WHEN 'DRAFT' THEN 'DRAFT'::generic_status_t
                    WHEN 'OPEN' THEN 'OPEN'::generic_status_t
                    WHEN 'APPROVED' THEN 'APPROVED'::generic_status_t
                    WHEN 'CONVERTED' THEN 'APPROVED'::generic_status_t
                    WHEN 'COMPLETED' THEN 'CLOSED'::generic_status_t
                    WHEN 'CLOSED' THEN 'CLOSED'::generic_status_t
                    WHEN 'CANCELLED' THEN 'CANCELLED'::generic_status_t
                    WHEN 'REJECTED' THEN 'REJECTED'::generic_status_t
                    ELSE 'DRAFT'::generic_status_t
                END
            );
    END IF;

    ALTER TABLE purchase_order
        ALTER COLUMN status SET DEFAULT 'DRAFT'::generic_status_t,
        ALTER COLUMN status SET NOT NULL;
END $$;
