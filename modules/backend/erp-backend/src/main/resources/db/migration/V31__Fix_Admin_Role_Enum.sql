-- V31: Fix Admin Role Enum

UPDATE auth_users SET role = 'ROLE_ADMIN' WHERE email = 'admin@local.erp' AND role = 'ADMIN';
