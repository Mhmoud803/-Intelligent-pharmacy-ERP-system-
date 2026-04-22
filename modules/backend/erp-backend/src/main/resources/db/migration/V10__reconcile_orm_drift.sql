-- =============================================================================
-- V10 — Reconcile ORM drift introduced by Hibernate ddl-auto=update.
--
-- Background:
--   During development, spring.jpa.hibernate.ddl-auto was set to "update",
--   so Hibernate eagerly created columns for every @Entity it scanned —
--   including the obsolete/unused shared entity class
--   com.erp.shared.entity.Location, which mapped its parent FK to the
--   column name "parent_location" (the active inventory entity
--   com.erp.inventory.entity.Location uses "parent_location_id").
--
--   That duplicated FK column has never been populated (0 rows reference it)
--   and is no longer referenced by any code path. This migration removes it
--   so the schema matches the live, authoritative ORM definition
--   (com.erp.inventory.entity.Location).
--
-- Pre-flight check (run before applying in prod, if desired):
--   SELECT COUNT(*) FROM location WHERE parent_location IS NOT NULL;
--   -- Must return 0; migration is a no-op for row data.
-- =============================================================================

DO $$
BEGIN
    -- Drop the orphan column only if it exists (idempotent; safe to re-run).
    IF EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = 'public'
          AND table_name = 'location'
          AND column_name = 'parent_location'
    ) THEN
        -- Defensive guard: refuse to drop if someone populated it in the meantime.
        IF (SELECT COUNT(*) FROM location WHERE parent_location IS NOT NULL) > 0 THEN
            RAISE EXCEPTION
                'V10: refusing to drop location.parent_location — column has data. '
                'Backfill into parent_location_id first, then re-run migration.';
        END IF;

        ALTER TABLE location DROP COLUMN parent_location;
    END IF;
END$$;
