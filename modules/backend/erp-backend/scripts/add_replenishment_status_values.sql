-- Add SENT and RECEIVED to generic_status_t for replenishment status workflow (POV-INV-025).
-- Run after create_replenishment_request_table.sql if you use status transitions APPROVED -> SENT -> RECEIVED.
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_enum e
                   JOIN pg_type t ON e.enumtypid = t.oid
                   WHERE t.typname = 'generic_status_t' AND e.enumlabel = 'SENT') THEN
        ALTER TYPE generic_status_t ADD VALUE 'SENT';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_enum e
                   JOIN pg_type t ON e.enumtypid = t.oid
                   WHERE t.typname = 'generic_status_t' AND e.enumlabel = 'RECEIVED') THEN
        ALTER TYPE generic_status_t ADD VALUE 'RECEIVED';
    END IF;
END $$;
