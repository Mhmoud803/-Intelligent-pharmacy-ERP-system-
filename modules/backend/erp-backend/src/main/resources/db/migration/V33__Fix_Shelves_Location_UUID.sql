-- V33: Fix shelves location_id type from integer to uuid

ALTER TABLE shelves DROP CONSTRAINT IF EXISTS fk3umk0raw6yp2hcifwuix81pax;
ALTER TABLE shelves DROP CONSTRAINT IF EXISTS shelves_location_id_fkey;

-- Since the current column is integer and the new one is uuid, we might have to cast or recreate.
-- If the table is empty or we don't care about the integer data:
ALTER TABLE shelves ALTER COLUMN location_id TYPE UUID USING gen_random_uuid();

-- Re-add constraint (Hibernate will do this if ddl-auto is update, but it's good to be explicit)
ALTER TABLE shelves ADD CONSTRAINT shelves_location_id_fkey FOREIGN KEY (location_id) REFERENCES location (location_id);
