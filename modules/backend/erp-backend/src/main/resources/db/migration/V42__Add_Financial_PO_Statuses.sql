-- V39__Add_Financial_PO_Statuses.sql
-- Add new statuses to generic_status_t for Financial Separation of Duties in P2P

ALTER TYPE generic_status_t ADD VALUE IF NOT EXISTS 'PENDING_FINANCE_APPROVAL';
ALTER TYPE generic_status_t ADD VALUE IF NOT EXISTS 'READY_FOR_RECEIVING';
ALTER TYPE generic_status_t ADD VALUE IF NOT EXISTS 'RECEIVED';
ALTER TYPE generic_status_t ADD VALUE IF NOT EXISTS 'RETURNED_TO_SUPPLIER';
