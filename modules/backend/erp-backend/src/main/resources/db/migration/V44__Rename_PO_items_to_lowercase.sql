-- V43__Rename_PO_items_to_lowercase.sql
-- Drop the empty po_items if hibernate accidentally created it
DROP TABLE IF EXISTS po_items;

-- Rename the legacy table to match hibernate naming strategy
ALTER TABLE "PO_items" RENAME TO po_items;
