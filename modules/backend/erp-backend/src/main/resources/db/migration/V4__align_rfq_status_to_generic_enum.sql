-- Align RFQ status column with generic_status_t used by backend converters and services
-- Handles legacy schemas where request_for_quotation.status is VARCHAR with old check constraint
DO $$
BEGIN
    -- Drop legacy check constraint if present (varchar status era)
    IF EXISTS (
        SELECT 1
        FROM pg_constraint c
        JOIN pg_class t ON t.oid = c.conrelid
        WHERE t.relname = 'request_for_quotation'
          AND c.conname = 'request_for_quotation_status_check'
    ) THEN
        ALTER TABLE request_for_quotation
            DROP CONSTRAINT request_for_quotation_status_check;
    END IF;

    -- Ensure no nulls before converting/setting NOT NULL
    UPDATE request_for_quotation
    SET status = 'DRAFT'
    WHERE status IS NULL;

    -- Convert to generic_status_t only when not already on that enum
    IF EXISTS (
        SELECT 1
        FROM information_schema.columns c
        WHERE c.table_schema = 'public'
          AND c.table_name = 'request_for_quotation'
          AND c.column_name = 'status'
          AND (c.data_type <> 'USER-DEFINED' OR c.udt_name <> 'generic_status_t')
    ) THEN
        ALTER TABLE request_for_quotation
            ALTER COLUMN status TYPE generic_status_t
            USING (
                CASE UPPER(status::text)
                    WHEN 'DRAFT' THEN 'DRAFT'::generic_status_t
                    WHEN 'PENDING_APPROVAL' THEN 'OPEN'::generic_status_t
                    WHEN 'OPEN' THEN 'OPEN'::generic_status_t
                    WHEN 'QUOTED' THEN 'APPROVED'::generic_status_t
                    WHEN 'APPROVED' THEN 'APPROVED'::generic_status_t
                    WHEN 'CONVERTED' THEN 'CLOSED'::generic_status_t
                    WHEN 'CLOSED' THEN 'CLOSED'::generic_status_t
                    WHEN 'REJECTED' THEN 'REJECTED'::generic_status_t
                    WHEN 'CANCELLED' THEN 'CANCELLED'::generic_status_t
                    ELSE 'DRAFT'::generic_status_t
                END
            );
    END IF;

    ALTER TABLE request_for_quotation
        ALTER COLUMN status SET DEFAULT 'DRAFT'::generic_status_t,
        ALTER COLUMN status SET NOT NULL;
END $$;
