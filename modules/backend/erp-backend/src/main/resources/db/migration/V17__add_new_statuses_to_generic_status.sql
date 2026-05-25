-- Add new supply chain workflow statuses to the generic_status_t enum
ALTER TYPE generic_status_t ADD VALUE IF NOT EXISTS 'PENDING';
ALTER TYPE generic_status_t ADD VALUE IF NOT EXISTS 'PENDING_PURCHASE';
ALTER TYPE generic_status_t ADD VALUE IF NOT EXISTS 'FULFILLED';
