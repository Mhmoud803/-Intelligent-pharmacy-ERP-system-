-- =============================================================================
-- 09_purchases_module_mock_data.sql
-- Comprehensive mock data for the Purchases module.
-- =============================================================================
-- Populates every table owned by the purchases module with realistic,
-- self-consistent data so the purchases UI (RFQs, quotations, POs, warehouse
-- requests) has something to render end-to-end.
--
-- Tables covered:
--   - supplier                  (upsert 5 Egyptian pharma suppliers)
--   - users                     (upsert one purchases user, needed for FKs)
--   - request_for_quotation     (IDs 2000..2007)
--   - rfq_items                 (line items for each RFQ)
--   - rfq_quotation             (supplier responses to RFQs)
--   - rfq_quotation_item        (line items inside each quotation)
--   - purchase_order            (po_number = 'MOCK-PO-2001'..'MOCK-PO-2010')
--   - "PO_items"                (PO line items, quoted identifier)
--   - replenishment_request     (warehouse replenishment requests)
--
-- Characteristics:
--   - Idempotent: safe to re-run. Uses ON CONFLICT for master data and
--     deletes previously-seeded mock rows by their fixed key ranges / markers
--     before inserting, so there are no duplicates.
--   - Compatible with the current generic_status_t enum (V4..V7 migrations):
--     valid values are DRAFT, OPEN, APPROVED, REJECTED, CLOSED, CANCELLED.
--   - All FKs resolved against real supplier_id / product_id / location_id
--     values seeded by earlier mock scripts.
--
-- Run:
--   PGPASSWORD=<pw> psql -h localhost -U postgres -d pharmacy \
--     -f modules/backend/erp-backend/src/main/resources/mock-data/09_purchases_module_mock_data.sql
-- =============================================================================

BEGIN;

-- ============================================
-- 1. Suppliers (master data, idempotent upsert)
-- ============================================
INSERT INTO supplier
    (supplier_id, supplier_name, supplier_phone, supplier_email, country, rating, currency, active_status)
VALUES
    (101, 'شركة الأدوية المتحدة',     '+20123456789', 'contact@united-pharma.com', 'Egypt', 4.5, 'EGP', 'ACTIVE'),
    (102, 'مؤسسة الصحة الدوائية',     '+20111222333', 'sales@health-pharma.com',   'Egypt', 4.2, 'EGP', 'ACTIVE'),
    (103, 'شركة النيل للأدوية',       '+20155666777', 'info@nile-pharma.com',      'Egypt', 4.8, 'EGP', 'ACTIVE'),
    (104, 'المجموعة الطبية العربية', '+20188999000', 'orders@arab-medical.com',   'Egypt', 4.0, 'EGP', 'ACTIVE'),
    (105, 'فارماكير للتوزيع',         '+20199888777', 'supply@pharmacare.com',     'Egypt', 3.9, 'EGP', 'ACTIVE')
ON CONFLICT (supplier_id) DO UPDATE SET
    supplier_name  = EXCLUDED.supplier_name,
    supplier_phone = EXCLUDED.supplier_phone,
    supplier_email = EXCLUDED.supplier_email,
    country        = EXCLUDED.country,
    rating         = EXCLUDED.rating,
    currency       = EXCLUDED.currency,
    active_status  = EXCLUDED.active_status;

-- ============================================
-- 2. User (FK target for RFQ.user_id and PO.requested_by)
-- ============================================
-- Create a dedicated purchases user if one does not exist. We do NOT hard-code
-- a user_id so we don't clash with sequences; instead we upsert by unique
-- user_name and resolve the id later.
INSERT INTO users
    (user_name, password_hash, full_name, email, phone, status)
VALUES
    ('purchases_mock',
     '$2a$10$DummyHashForMockDataOnlyNotForProdUseXXXXXXXXXXXXXXXXXXXXX',
     'Purchases Mock User',
     'purchases.mock@example.com',
     '+201000000000',
     'ACTIVE')
ON CONFLICT (user_name) DO UPDATE SET
    full_name = EXCLUDED.full_name,
    email     = EXCLUDED.email,
    phone     = EXCLUDED.phone,
    status    = EXCLUDED.status;

-- ============================================
-- 3. Clean prior runs of THIS script's mock rows
--    (so re-running does not duplicate).
-- ============================================

-- Purchase order items → purchase orders for our MOCK-PO-* numbers
DELETE FROM "PO_items"
 WHERE po_id IN (SELECT po_id FROM purchase_order WHERE po_number LIKE 'MOCK-PO-%');
DELETE FROM purchase_order
 WHERE po_number LIKE 'MOCK-PO-%';

-- RFQ quotation items → quotations → rfq_items → RFQs (IDs 2000..2007)
DELETE FROM rfq_quotation_item
 WHERE quotation_id IN (SELECT quotation_id FROM rfq_quotation WHERE rfq_id BETWEEN 2000 AND 2007);
DELETE FROM rfq_quotation
 WHERE rfq_id BETWEEN 2000 AND 2007;
DELETE FROM rfq_items
 WHERE rfq_id BETWEEN 2000 AND 2007;
DELETE FROM request_for_quotation
 WHERE rfq_id BETWEEN 2000 AND 2007;

-- Warehouse / replenishment requests we seeded previously
-- (tagged by product_id in the marker set AND req_loc_id = 1 AND within 14 days).
DELETE FROM replenishment_request
 WHERE req_loc_id = 1
   AND requested_date >= CURRENT_DATE - INTERVAL '14 days'
   AND product_id IN (1, 4, 5, 10, 11, 13, 16, 18, 20);

-- ============================================
-- 4. Resolve the purchases mock user id once
-- ============================================
DO $$
DECLARE
    v_user_id BIGINT;
BEGIN
    SELECT user_id INTO v_user_id FROM users WHERE user_name = 'purchases_mock';

    IF v_user_id IS NULL THEN
        RAISE EXCEPTION 'purchases_mock user is missing after upsert';
    END IF;

    -- Cache into a temp table so the rest of the script (outside the DO block)
    -- can read it without re-querying by name every time.
    CREATE TEMP TABLE IF NOT EXISTS _mock_ctx (user_id BIGINT) ON COMMIT DROP;
    DELETE FROM _mock_ctx;
    INSERT INTO _mock_ctx (user_id) VALUES (v_user_id);
END $$;

-- ============================================
-- 5. Request For Quotation (RFQs) — 8 RFQs, IDs 2000..2007
--    covering every status in generic_status_t.
-- ============================================
INSERT INTO request_for_quotation (rfq_id, user_id, created_date, status)
SELECT rfq_id, (SELECT user_id FROM _mock_ctx), created_date, status::generic_status_t
FROM (VALUES
    (2000, CURRENT_DATE - INTERVAL '1 day',  'DRAFT'),
    (2001, CURRENT_DATE - INTERVAL '3 days', 'OPEN'),
    (2002, CURRENT_DATE - INTERVAL '5 days', 'OPEN'),
    (2003, CURRENT_DATE - INTERVAL '7 days', 'APPROVED'),
    (2004, CURRENT_DATE - INTERVAL '9 days', 'APPROVED'),
    (2005, CURRENT_DATE - INTERVAL '12 days','CLOSED'),
    (2006, CURRENT_DATE - INTERVAL '4 days', 'REJECTED'),
    (2007, CURRENT_DATE - INTERVAL '2 days', 'CANCELLED')
) AS v(rfq_id, created_date, status);

-- RFQ line items (product ids 1..20 are the baseline pharma SKUs)
INSERT INTO rfq_items (rfq_id, product_id, qty) VALUES
    -- RFQ 2000 (DRAFT) — being composed, small order
    (2000, 4,  40),   -- Paracetamol 500mg
    (2000, 6,  60),   -- Aspirin 100mg

    -- RFQ 2001 (OPEN, 0 responses) — awaiting suppliers
    (2001, 1,  30),   -- Amoxicillin 500mg
    (2001, 5,  25),   -- Ibuprofen 400mg
    (2001, 10, 40),   -- Vitamin D3 1000IU
    (2001, 4,  50),   -- Paracetamol 500mg

    -- RFQ 2002 (OPEN, 1 response coming) — mid-size order
    (2002, 18, 100),  -- Omeprazole 20mg
    (2002, 13, 80),   -- Metformin 500mg
    (2002, 6,  60),   -- Aspirin 100mg

    -- RFQ 2003 (APPROVED, winning supplier picked) — 2 responses
    (2003, 11, 200),  -- Vitamin C 1000mg
    (2003, 12, 100),  -- Multivitamin Complex
    (2003, 4,  75),   -- Paracetamol 500mg
    (2003, 1,  45),   -- Amoxicillin 500mg

    -- RFQ 2004 (APPROVED, single-supplier sole source)
    (2004, 16, 20),   -- Salbutamol Inhaler
    (2004, 17, 18),   -- Beclomethasone Inhaler

    -- RFQ 2005 (CLOSED, already converted to a PO)
    (2005, 7,  30),   -- Amlodipine 5mg
    (2005, 8,  25),   -- Atorvastatin 20mg
    (2005, 9,  20),   -- Metoprolol 50mg

    -- RFQ 2006 (REJECTED, prices unacceptable)
    (2006, 15, 10),   -- Insulin Pen 100IU
    (2006, 14, 50),   -- Glucose Test Strips

    -- RFQ 2007 (CANCELLED, demand withdrawn)
    (2007, 20, 40);   -- Hydrocortisone Cream 1%

-- ============================================
-- 6. RFQ Quotations (supplier responses)
-- ============================================

-- RFQ 2002: one response from supplier 101
INSERT INTO rfq_quotation
    (rfq_id, supplier_id, supplier_name, rfq_number, quotation_date, currency,
     subtotal, tax, grand_total, delivery_lead_time_days)
VALUES
    (2002, 101, 'شركة الأدوية المتحدة', 'Q-2026-2002-A',
     CURRENT_DATE - INTERVAL '2 days', 'EGP',
     4500.00, 630.00, 5130.00, 7);

-- RFQ 2003: two competing responses (102 wins on price, 103 on speed)
INSERT INTO rfq_quotation
    (rfq_id, supplier_id, supplier_name, rfq_number, quotation_date, currency,
     subtotal, tax, grand_total, delivery_lead_time_days)
VALUES
    (2003, 102, 'مؤسسة الصحة الدوائية', 'HSP-2026-2003-A',
     CURRENT_DATE - INTERVAL '4 days', 'EGP',
     8200.00, 1148.00, 9348.00, 5),
    (2003, 103, 'شركة النيل للأدوية',   'NP-2026-2003-B',
     CURRENT_DATE - INTERVAL '3 days', 'EGP',
     9500.00, 1330.00, 10830.00, 10);

-- RFQ 2004: single supplier sole-sourced response
INSERT INTO rfq_quotation
    (rfq_id, supplier_id, supplier_name, rfq_number, quotation_date, currency,
     subtotal, tax, grand_total, delivery_lead_time_days)
VALUES
    (2004, 104, 'المجموعة الطبية العربية', 'AMG-2026-2004',
     CURRENT_DATE - INTERVAL '6 days', 'EGP',
     7800.00, 1092.00, 8892.00, 12);

-- RFQ 2005: one response (then PO created)
INSERT INTO rfq_quotation
    (rfq_id, supplier_id, supplier_name, rfq_number, quotation_date, currency,
     subtotal, tax, grand_total, delivery_lead_time_days)
VALUES
    (2005, 105, 'فارماكير للتوزيع', 'PC-2026-2005',
     CURRENT_DATE - INTERVAL '10 days', 'EGP',
     3400.00, 476.00, 3876.00, 8);

-- ============================================
-- 7. RFQ Quotation Items
-- ============================================
DO $$
DECLARE
    q_2002_a BIGINT;
    q_2003_a BIGINT;
    q_2003_b BIGINT;
    q_2004   BIGINT;
    q_2005   BIGINT;
BEGIN
    SELECT quotation_id INTO q_2002_a FROM rfq_quotation
     WHERE rfq_id = 2002 AND supplier_id = 101;
    SELECT quotation_id INTO q_2003_a FROM rfq_quotation
     WHERE rfq_id = 2003 AND supplier_id = 102;
    SELECT quotation_id INTO q_2003_b FROM rfq_quotation
     WHERE rfq_id = 2003 AND supplier_id = 103;
    SELECT quotation_id INTO q_2004   FROM rfq_quotation
     WHERE rfq_id = 2004 AND supplier_id = 104;
    SELECT quotation_id INTO q_2005   FROM rfq_quotation
     WHERE rfq_id = 2005 AND supplier_id = 105;

    -- RFQ 2002 / Supplier 101
    INSERT INTO rfq_quotation_item (quotation_id, product_id, product_name, quantity, unit_price, total_price) VALUES
        (q_2002_a, 18, 'Omeprazole 20mg', 100, 15.00, 1500.00),
        (q_2002_a, 13, 'Metformin 500mg',  80, 20.00, 1600.00),
        (q_2002_a, 6,  'Aspirin 100mg',    60, 23.33, 1400.00);

    -- RFQ 2003 / Supplier 102 (winning)
    INSERT INTO rfq_quotation_item (quotation_id, product_id, product_name, quantity, unit_price, total_price) VALUES
        (q_2003_a, 11, 'Vitamin C 1000mg',     200, 18.00, 3600.00),
        (q_2003_a, 12, 'Multivitamin Complex', 100, 30.00, 3000.00),
        (q_2003_a, 4,  'Paracetamol 500mg',     75, 10.00,  750.00),
        (q_2003_a, 1,  'Amoxicillin 500mg',     45, 18.89,  850.00);

    -- RFQ 2003 / Supplier 103 (partial, 3 of 4 items)
    INSERT INTO rfq_quotation_item (quotation_id, product_id, product_name, quantity, unit_price, total_price) VALUES
        (q_2003_b, 11, 'Vitamin C 1000mg',     200, 20.00, 4000.00),
        (q_2003_b, 12, 'Multivitamin Complex', 100, 35.00, 3500.00),
        (q_2003_b, 4,  'Paracetamol 500mg',     75, 26.67, 2000.00);

    -- RFQ 2004 / Supplier 104 (sole source)
    INSERT INTO rfq_quotation_item (quotation_id, product_id, product_name, quantity, unit_price, total_price) VALUES
        (q_2004, 16, 'Salbutamol Inhaler',     20, 210.00, 4200.00),
        (q_2004, 17, 'Beclomethasone Inhaler', 18, 200.00, 3600.00);

    -- RFQ 2005 / Supplier 105
    INSERT INTO rfq_quotation_item (quotation_id, product_id, product_name, quantity, unit_price, total_price) VALUES
        (q_2005, 7, 'Amlodipine 5mg',    30, 40.00, 1200.00),
        (q_2005, 8, 'Atorvastatin 20mg', 25, 60.00, 1500.00),
        (q_2005, 9, 'Metoprolol 50mg',   20, 35.00,  700.00);
END $$;

-- ============================================
-- 8. Purchase Orders
--    po_number uses the 'MOCK-PO-' prefix so cleanup is safe.
--    status uses generic_status_t: DRAFT, OPEN, APPROVED, REJECTED, CLOSED, CANCELLED
-- ============================================
INSERT INTO purchase_order
    (po_number, order_date, expected_date, supplier_id, requested_by, status, total_amount, rfq_id)
SELECT
    po_number,
    order_date,
    expected_date,
    supplier_id,
    (SELECT user_id FROM _mock_ctx)::integer,
    status::generic_status_t,
    total_amount,
    rfq_id
FROM (VALUES
    -- po_number,      order_date,                          expected_date,                          supplier_id, status,      total_amount, rfq_id
    ('MOCK-PO-2001', CURRENT_DATE - INTERVAL '2 days',    NULL::date,                              101,         'DRAFT',     12500,        NULL::bigint),
    ('MOCK-PO-2002', CURRENT_DATE - INTERVAL '5 days',    CURRENT_DATE + INTERVAL '10 days',       102,         'OPEN',       8750,        NULL::bigint),
    ('MOCK-PO-2003', CURRENT_DATE - INTERVAL '7 days',    CURRENT_DATE,                            103,         'APPROVED',  15200,        NULL::bigint),
    ('MOCK-PO-2004', CURRENT_DATE - INTERVAL '20 days',   CURRENT_DATE - INTERVAL '3 days',        104,         'APPROVED',  18900,        NULL::bigint),
    ('MOCK-PO-2005', CURRENT_DATE - INTERVAL '12 days',   CURRENT_DATE + INTERVAL '3 days',        105,         'APPROVED',  11200,        2005::bigint),
    ('MOCK-PO-2006', CURRENT_DATE - INTERVAL '30 days',   CURRENT_DATE - INTERVAL '15 days',       101,         'CLOSED',     9600,        NULL::bigint),
    ('MOCK-PO-2007', CURRENT_DATE - INTERVAL '8 days',    NULL::date,                              102,         'CANCELLED',  7500,        NULL::bigint),
    ('MOCK-PO-2008', CURRENT_DATE - INTERVAL '2 days',    CURRENT_DATE + INTERVAL '5 days',        103,         'OPEN',      13400,        NULL::bigint),
    ('MOCK-PO-2009', CURRENT_DATE - INTERVAL '10 days',   CURRENT_DATE + INTERVAL '20 days',       104,         'APPROVED',  22500,        NULL::bigint),
    ('MOCK-PO-2010', CURRENT_DATE,                        NULL::date,                              105,         'DRAFT',      6800,        NULL::bigint)
) AS v(po_number, order_date, expected_date, supplier_id, status, total_amount, rfq_id);

-- ============================================
-- 9. Purchase Order Items (legacy quoted table "PO_items")
--    Columns: po_id, prod_id, unit_price (INT), qty_orderd (INT), discount NUMERIC(10,2)
-- ============================================
DO $$
DECLARE
    po_2001 BIGINT;
    po_2002 BIGINT;
    po_2003 BIGINT;
    po_2004 BIGINT;
    po_2005 BIGINT;
    po_2006 BIGINT;
    po_2007 BIGINT;
    po_2008 BIGINT;
    po_2009 BIGINT;
    po_2010 BIGINT;
BEGIN
    SELECT po_id INTO po_2001 FROM purchase_order WHERE po_number = 'MOCK-PO-2001';
    SELECT po_id INTO po_2002 FROM purchase_order WHERE po_number = 'MOCK-PO-2002';
    SELECT po_id INTO po_2003 FROM purchase_order WHERE po_number = 'MOCK-PO-2003';
    SELECT po_id INTO po_2004 FROM purchase_order WHERE po_number = 'MOCK-PO-2004';
    SELECT po_id INTO po_2005 FROM purchase_order WHERE po_number = 'MOCK-PO-2005';
    SELECT po_id INTO po_2006 FROM purchase_order WHERE po_number = 'MOCK-PO-2006';
    SELECT po_id INTO po_2007 FROM purchase_order WHERE po_number = 'MOCK-PO-2007';
    SELECT po_id INTO po_2008 FROM purchase_order WHERE po_number = 'MOCK-PO-2008';
    SELECT po_id INTO po_2009 FROM purchase_order WHERE po_number = 'MOCK-PO-2009';
    SELECT po_id INTO po_2010 FROM purchase_order WHERE po_number = 'MOCK-PO-2010';

    -- MOCK-PO-2001 DRAFT — Paracetamol + Aspirin, no discount
    INSERT INTO "PO_items" (po_id, prod_id, unit_price, qty_orderd, discount) VALUES
        (po_2001, 4,  10, 500, 0.00),
        (po_2001, 6,  15, 500, 0.00);

    -- MOCK-PO-2002 OPEN — antibiotics
    INSERT INTO "PO_items" (po_id, prod_id, unit_price, qty_orderd, discount) VALUES
        (po_2002, 1, 25, 150, 0.00),
        (po_2002, 2, 30, 100, 2.50),
        (po_2002, 3, 40,  50, 0.00);

    -- MOCK-PO-2003 APPROVED — cardiac drugs
    INSERT INTO "PO_items" (po_id, prod_id, unit_price, qty_orderd, discount) VALUES
        (po_2003, 7,  40, 200, 5.00),
        (po_2003, 8,  60, 120, 0.00),
        (po_2003, 9,  35, 160, 2.00);

    -- MOCK-PO-2004 APPROVED (late) — vitamins bulk
    INSERT INTO "PO_items" (po_id, prod_id, unit_price, qty_orderd, discount) VALUES
        (po_2004, 10, 20, 300, 0.00),
        (po_2004, 11, 18, 400, 3.00),
        (po_2004, 12, 30, 200, 5.00);

    -- MOCK-PO-2005 APPROVED (from RFQ 2005) — Amlodipine, Atorvastatin, Metoprolol
    INSERT INTO "PO_items" (po_id, prod_id, unit_price, qty_orderd, discount) VALUES
        (po_2005, 7, 40,  30, 0.00),
        (po_2005, 8, 60,  25, 0.00),
        (po_2005, 9, 35,  20, 0.00);

    -- MOCK-PO-2006 CLOSED (completed, delivered on time)
    INSERT INTO "PO_items" (po_id, prod_id, unit_price, qty_orderd, discount) VALUES
        (po_2006, 4,  10, 600, 2.00),
        (po_2006, 5,  12, 300, 0.00);

    -- MOCK-PO-2007 CANCELLED
    INSERT INTO "PO_items" (po_id, prod_id, unit_price, qty_orderd, discount) VALUES
        (po_2007, 13, 20, 200, 0.00),
        (po_2007, 18, 15, 250, 0.00);

    -- MOCK-PO-2008 OPEN — respiratory
    INSERT INTO "PO_items" (po_id, prod_id, unit_price, qty_orderd, discount) VALUES
        (po_2008, 16, 210, 40, 10.00),
        (po_2008, 17, 200, 25, 0.00);

    -- MOCK-PO-2009 APPROVED — long lead time, diabetes care
    INSERT INTO "PO_items" (po_id, prod_id, unit_price, qty_orderd, discount) VALUES
        (po_2009, 13,  20, 500, 5.00),
        (po_2009, 14,  50, 200, 0.00),
        (po_2009, 15, 350,  30, 0.00);

    -- MOCK-PO-2010 DRAFT — topical
    INSERT INTO "PO_items" (po_id, prod_id, unit_price, qty_orderd, discount) VALUES
        (po_2010, 20, 45, 100, 0.00),
        (po_2010, 19, 30, 120, 0.00);
END $$;

-- ============================================
-- 10. Replenishment (warehouse) requests
--     status is generic_status_t; location 1 = Main Warehouse.
-- ============================================
INSERT INTO replenishment_request
    (req_loc_id, supplier_id, product_id, status, requested_qty, requested_date)
VALUES
    (1, 101, 1,  'OPEN'::generic_status_t,     120, CURRENT_DATE - INTERVAL '1 day'),
    (1, NULL,4,  'OPEN'::generic_status_t,     300, CURRENT_DATE - INTERVAL '2 days'),
    (1, 102, 5,  'DRAFT'::generic_status_t,    150, CURRENT_DATE - INTERVAL '3 days'),
    (1, 103, 10, 'APPROVED'::generic_status_t, 200, CURRENT_DATE - INTERVAL '5 days'),
    (1, 104, 11, 'APPROVED'::generic_status_t, 250, CURRENT_DATE - INTERVAL '6 days'),
    (1, 105, 13, 'CLOSED'::generic_status_t,   180, CURRENT_DATE - INTERVAL '10 days'),
    (1, 101, 16, 'REJECTED'::generic_status_t,  40, CURRENT_DATE - INTERVAL '8 days'),
    (1, 102, 18, 'CANCELLED'::generic_status_t, 90, CURRENT_DATE - INTERVAL '7 days'),
    (1, NULL,20, 'OPEN'::generic_status_t,      75, CURRENT_DATE - INTERVAL '4 days');

-- ============================================
-- 11. Re-sync sequences to MAX(id) so subsequent inserts by the app do not
--     collide with our hard-coded RFQ ids (2000..2007). For sequences where
--     we did not hard-code ids we still resync for safety.
-- ============================================
DO $$
DECLARE
    max_id BIGINT;
BEGIN
    -- request_for_quotation
    SELECT MAX(rfq_id) INTO max_id FROM request_for_quotation;
    IF max_id IS NULL THEN
        PERFORM setval('request_for_quotation_rfq_id_seq', 1, false);
    ELSE
        PERFORM setval('request_for_quotation_rfq_id_seq', max_id, true);
    END IF;

    -- rfq_items
    SELECT MAX(rfq_item_id) INTO max_id FROM rfq_items;
    IF max_id IS NULL THEN
        PERFORM setval('rfq_items_rfq_item_id_seq', 1, false);
    ELSE
        PERFORM setval('rfq_items_rfq_item_id_seq', max_id, true);
    END IF;

    -- rfq_quotation
    SELECT MAX(quotation_id) INTO max_id FROM rfq_quotation;
    IF max_id IS NULL THEN
        PERFORM setval('rfq_quotation_quotation_id_seq', 1, false);
    ELSE
        PERFORM setval('rfq_quotation_quotation_id_seq', max_id, true);
    END IF;

    -- rfq_quotation_item
    SELECT MAX(quotation_item_id) INTO max_id FROM rfq_quotation_item;
    IF max_id IS NULL THEN
        PERFORM setval('rfq_quotation_item_quotation_item_id_seq', 1, false);
    ELSE
        PERFORM setval('rfq_quotation_item_quotation_item_id_seq', max_id, true);
    END IF;

    -- purchase_order
    SELECT MAX(po_id) INTO max_id FROM purchase_order;
    IF max_id IS NULL THEN
        PERFORM setval('purchase_order_po_id_seq', 1, false);
    ELSE
        PERFORM setval('purchase_order_po_id_seq', max_id, true);
    END IF;

    -- PO_items (quoted sequence name)
    SELECT MAX(line_id) INTO max_id FROM "PO_items";
    IF max_id IS NULL THEN
        PERFORM setval('"PO_items_line_id_seq"', 1, false);
    ELSE
        PERFORM setval('"PO_items_line_id_seq"', max_id, true);
    END IF;

    -- replenishment_request
    SELECT MAX(rep_id) INTO max_id FROM replenishment_request;
    IF max_id IS NULL THEN
        PERFORM setval('replenishment_request_rep_id_seq', 1, false);
    ELSE
        PERFORM setval('replenishment_request_rep_id_seq', max_id, true);
    END IF;

    -- supplier (we inserted fixed IDs 101..105; keep the sequence ahead of them)
    SELECT MAX(supplier_id) INTO max_id FROM supplier;
    IF max_id IS NULL THEN
        PERFORM setval('supplier_supplier_id_seq', 1, false);
    ELSE
        PERFORM setval('supplier_supplier_id_seq', max_id, true);
    END IF;
END $$;

COMMIT;

-- ============================================
-- 12. Verification report
-- ============================================
SELECT 'supplier'                AS table_name, COUNT(*) AS rows FROM supplier
UNION ALL SELECT 'users (purchases_mock)',     COUNT(*) FROM users WHERE user_name = 'purchases_mock'
UNION ALL SELECT 'request_for_quotation (mock 2000-2007)', COUNT(*) FROM request_for_quotation WHERE rfq_id BETWEEN 2000 AND 2007
UNION ALL SELECT 'rfq_items (mock)',            COUNT(*) FROM rfq_items     WHERE rfq_id BETWEEN 2000 AND 2007
UNION ALL SELECT 'rfq_quotation (mock)',        COUNT(*) FROM rfq_quotation WHERE rfq_id BETWEEN 2000 AND 2007
UNION ALL SELECT 'rfq_quotation_item (mock)',   COUNT(*) FROM rfq_quotation_item
    WHERE quotation_id IN (SELECT quotation_id FROM rfq_quotation WHERE rfq_id BETWEEN 2000 AND 2007)
UNION ALL SELECT 'purchase_order (MOCK-PO-*)',  COUNT(*) FROM purchase_order WHERE po_number LIKE 'MOCK-PO-%'
UNION ALL SELECT 'PO_items (MOCK-PO-*)',        COUNT(*) FROM "PO_items"
    WHERE po_id IN (SELECT po_id FROM purchase_order WHERE po_number LIKE 'MOCK-PO-%')
UNION ALL SELECT 'replenishment_request (recent, loc=1)', COUNT(*) FROM replenishment_request
    WHERE req_loc_id = 1 AND requested_date >= CURRENT_DATE - INTERVAL '14 days'
ORDER BY table_name;

SELECT '✅ Purchases module mock data seeded successfully.' AS message;
