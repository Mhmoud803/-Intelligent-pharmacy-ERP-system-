-- V30: Seed Core Topology and Admin User

-- 1. Upsert Main Warehouse Location
INSERT INTO location (location_id, location_name, location_type, is_direct_to_main, address, status)
VALUES ('11111111-1111-1111-1111-111111111111', 'Main Warehouse', 'WAREHOUSE', true, 'HQ', 'ACTIVE')
ON CONFLICT (location_id) DO UPDATE 
SET location_name = EXCLUDED.location_name,
    location_type = EXCLUDED.location_type,
    status = EXCLUDED.status;

-- 2. Upsert Pharmacy Inventory Location
INSERT INTO location (location_id, location_name, location_type, is_direct_to_main, address, status, parent_location_id)
VALUES ('22222222-2222-2222-2222-222222222222', 'Pharmacy Inventory', 'PHARMACY', true, 'Branch 1', 'ACTIVE', '11111111-1111-1111-1111-111111111111')
ON CONFLICT (location_id) DO UPDATE 
SET location_name = EXCLUDED.location_name,
    location_type = EXCLUDED.location_type,
    status = EXCLUDED.status,
    parent_location_id = EXCLUDED.parent_location_id;

-- 3. Upsert Admin User (using a common bcrypt hash for 'password')
INSERT INTO auth_users (id, location_id, email, password, role, full_name)
VALUES ('33333333-3333-3333-3333-333333333333', '11111111-1111-1111-1111-111111111111', 'admin@local.erp', '$2a$10$wY1vzscXQ/D7i4rE408gLOfbM/S7zQk0b0M7.D2.E.4/u/vQ5m/9C', 'ROLE_ADMIN', 'System Administrator')
ON CONFLICT (email) DO UPDATE 
SET location_id = EXCLUDED.location_id,
    password = EXCLUDED.password,
    role = EXCLUDED.role,
    full_name = EXCLUDED.full_name;
