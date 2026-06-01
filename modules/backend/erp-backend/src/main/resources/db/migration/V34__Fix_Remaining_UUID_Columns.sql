-- V34: Fix remaining location and product references from Integer to UUID

TRUNCATE TABLE stock_transfer CASCADE;
ALTER TABLE stock_transfer ALTER COLUMN destination_inventory_id TYPE UUID USING NULL;

TRUNCATE TABLE replenishment_request CASCADE;
ALTER TABLE replenishment_request ALTER COLUMN req_loc_id TYPE UUID USING NULL;
ALTER TABLE replenishment_request ALTER COLUMN product_id TYPE UUID USING NULL;

TRUNCATE TABLE stock_level_transaction CASCADE;
ALTER TABLE stock_level_transaction ALTER COLUMN stock_level_id TYPE UUID USING NULL;

TRUNCATE TABLE "Supplier_Product" CASCADE;
ALTER TABLE "Supplier_Product" ALTER COLUMN product_id TYPE UUID USING NULL;
