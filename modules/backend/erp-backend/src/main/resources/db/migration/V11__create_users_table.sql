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

INSERT INTO auth_users (email, password, role)
VALUES
('admin@company.com', '$2b$12$LUf4YYICsOki0sVMcM0/3.gdtOXJWCnMqh/eHJURiZpzj64X3JvYG', 'ROLE_GENERAL_MANAGER'),
('inventory@company.com', '$2b$12$Iyg90DcOxGrziT1QcL.18O0qaymtxx/SigFnNwcGbI3Tt8LoQol/G', 'ROLE_INVENTORY_MANAGER'),
('warehouse@company.com', '$2b$12$.ZqpK6Ucc8ia9/ELi2Y9L.91Koqh5nFDPOc6T36PpdMsf275bzEQ6', 'ROLE_WAREHOUSE_CLERK'),
('purchases@company.com', '$2b$12$Ba7qcz00BRxAbaOIQ4FekePhOvZbDK2402p5/TrNaMSQXc9zbQumO', 'ROLE_PURCHASES_OFFICER')
ON CONFLICT (email) DO NOTHING;
