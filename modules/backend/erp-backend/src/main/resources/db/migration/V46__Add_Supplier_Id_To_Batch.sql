-- V46__Add_Supplier_Id_To_Batch.sql
ALTER TABLE batches ADD COLUMN IF NOT EXISTS supplier_id BIGINT;
