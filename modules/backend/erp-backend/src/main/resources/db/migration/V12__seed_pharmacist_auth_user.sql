-- =====================================================================
-- V12__seed_pharmacist_auth_user.sql
-- =====================================================================
-- POS operator test account (login via /api/auth/login).
-- Table auth_users is used by Spring Security (see V11__create_users_table.sql).
-- Password: password123
-- =====================================================================

INSERT INTO auth_users (email, password, role)
VALUES (
    'pharmacist@erp.local',
    '$2b$12$tecPz1wNLz1UROj.egwo6uqeD6EkVpbyoRxKjU3CriYRwAYV9SA2q',
    'ROLE_PHARMACIST'
)
ON CONFLICT (email) DO NOTHING;
