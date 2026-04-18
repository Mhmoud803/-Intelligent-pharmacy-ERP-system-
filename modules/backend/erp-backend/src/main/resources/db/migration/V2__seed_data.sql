-- =====================================================================
-- V2__seed_data.sql
-- =====================================================================
-- Essential reference data the application needs in order to run:
--   * roles            -> from com.erp.shared.enums.RoleName
--   * a main warehouse -> required by inventory/warehouse flows and by
--                         many FKs in downstream seed data
--
-- Authentication was removed from the project, so NO user rows are
-- seeded here anymore.
--
-- All statements are idempotent (ON CONFLICT / WHERE NOT EXISTS) so
-- this file can be safely re-run via `flyway repair` or re-baselined.
-- =====================================================================


-- ---------------------------------------------------------------------
-- 1. Roles (mirrors com.erp.shared.enums.RoleName)
-- ---------------------------------------------------------------------
INSERT INTO roles (role_name)
VALUES
    ('admin'),
    ('inventory_manager'),
    ('supply_chain_manager'),
    ('procurement_officer'),
    ('warehouse_clerk'),
    ('pharmacy_manager'),
    ('main_warehouse_manager')
ON CONFLICT (role_name) DO NOTHING;


-- ---------------------------------------------------------------------
-- 2. Anchor location + main warehouse
--    (needed by many FKs; equivalent to legacy V5 bootstrap)
-- ---------------------------------------------------------------------
INSERT INTO location (location_name, location_type, address, status, is_direct_to_main)
SELECT 'Main Warehouse', 'warehouse', 'HQ - Ground Floor', 'ACTIVE', TRUE
WHERE NOT EXISTS (SELECT 1 FROM location WHERE location_name = 'Main Warehouse');

INSERT INTO warehouse (name, location, capacity, location_id)
SELECT
    'Main Warehouse',
    'HQ - Ground Floor',
    5000,
    (SELECT location_id FROM location WHERE location_name = 'Main Warehouse' LIMIT 1)
WHERE NOT EXISTS (SELECT 1 FROM warehouse WHERE name = 'Main Warehouse');


-- =====================================================================
-- END OF V2 SEED DATA
-- =====================================================================
