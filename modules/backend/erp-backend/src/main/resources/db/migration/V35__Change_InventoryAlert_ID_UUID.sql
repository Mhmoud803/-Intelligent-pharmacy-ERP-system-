-- V35: Change inventory_alert id from bigserial to UUID

TRUNCATE TABLE inventory_alert CASCADE;
ALTER TABLE inventory_alert ALTER COLUMN id DROP DEFAULT;
ALTER TABLE inventory_alert ALTER COLUMN id TYPE UUID USING gen_random_uuid();
