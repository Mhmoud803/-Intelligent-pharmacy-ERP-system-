-- =====================================================================
-- V11__create_users_table.sql
-- =====================================================================
-- Auth accounts (separate from legacy ERP users in public.users).
-- =====================================================================

CREATE TABLE IF NOT EXISTS auth_users (
    id BIGSERIAL PRIMARY KEY,
    email VARCHAR(255) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(50) NOT NULL
);

-- Default password for all seeded accounts is: password123
INSERT INTO auth_users (email, password, role)
VALUES
('admin@company.com', '$2b$12$tecPz1wNLz1UROj.egwo6uqeD6EkVpbyoRxKjU3CriYRwAYV9SA2q', 'ROLE_GENERAL_MANAGER'),
('inventory@company.com', '$2b$12$tecPz1wNLz1UROj.egwo6uqeD6EkVpbyoRxKjU3CriYRwAYV9SA2q', 'ROLE_INVENTORY_MANAGER'),
('warehouse@company.com', '$2b$12$tecPz1wNLz1UROj.egwo6uqeD6EkVpbyoRxKjU3CriYRwAYV9SA2q', 'ROLE_WAREHOUSE_CLERK'),
('purchases@company.com', '$2b$12$tecPz1wNLz1UROj.egwo6uqeD6EkVpbyoRxKjU3CriYRwAYV9SA2q', 'ROLE_PURCHASES_OFFICER')
ON CONFLICT (email) DO NOTHING;
