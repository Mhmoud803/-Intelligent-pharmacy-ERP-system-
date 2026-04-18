-- =============================================================================
-- RFQ Test Data Seed Script
-- =============================================================================
-- This script creates realistic RFQ test data for demonstrating:
-- - RFQ A: 0 responses (no supplier response yet)  - status OPEN
-- - RFQ B: 1 response (one supplier uploaded PDF and extracted successfully) - status APPROVED
-- - RFQ C: 2 responses (two suppliers responded; one success, one with partial data) - status APPROVED
--
-- Valid status values: DRAFT, OPEN, APPROVED, REJECTED, CLOSED, CANCELLED
--
-- Run with: psql -h localhost -U postgres -d pharmacy -f seed_rfq_test_data.sql
-- =============================================================================

-- ============================================
-- 1. Ensure we have test suppliers
-- ============================================
INSERT INTO supplier (supplier_id, supplier_name, supplier_phone, supplier_email, country, rating, currency, active_status)
VALUES 
    (101, 'شركة الأدوية المتحدة', '+20123456789', 'contact@united-pharma.com', 'Egypt', 4.5, 'EGP', 'ACTIVE'),
    (102, 'مؤسسة الصحة الدوائية', '+20111222333', 'sales@health-pharma.com', 'Egypt', 4.2, 'EGP', 'ACTIVE'),
    (103, 'شركة النيل للأدوية', '+20155666777', 'info@nile-pharma.com', 'Egypt', 4.8, 'EGP', 'ACTIVE'),
    (104, 'المجموعة الطبية العربية', '+20188999000', 'orders@arab-medical.com', 'Egypt', 4.0, 'EGP', 'ACTIVE'),
    (105, 'فارماكير للتوزيع', '+20199888777', 'supply@pharmacare.com', 'Egypt', 3.9, 'EGP', 'ACTIVE')
ON CONFLICT (supplier_id) DO UPDATE SET
    supplier_name = EXCLUDED.supplier_name,
    supplier_phone = EXCLUDED.supplier_phone,
    supplier_email = EXCLUDED.supplier_email,
    country = EXCLUDED.country,
    rating = EXCLUDED.rating,
    currency = EXCLUDED.currency,
    active_status = EXCLUDED.active_status;

-- ============================================
-- 2. Clean up existing test RFQs (IDs 1000-1002)
-- ============================================
DELETE FROM rfq_quotation_item WHERE quotation_id IN (
    SELECT quotation_id FROM rfq_quotation WHERE rfq_id BETWEEN 1000 AND 1002
);
DELETE FROM rfq_quotation WHERE rfq_id BETWEEN 1000 AND 1002;
DELETE FROM rfq_items WHERE rfq_id BETWEEN 1000 AND 1002;
DELETE FROM request_for_quotation WHERE rfq_id BETWEEN 1000 AND 1002;

-- ============================================
-- 3. Create RFQ A: No responses (0/5) - status OPEN
-- ============================================
INSERT INTO request_for_quotation (rfq_id, user_id, created_date, status)
VALUES (1000, 1, CURRENT_DATE - INTERVAL '3 days', 'OPEN');

-- RFQ A Items: Mix of real products (using actual product IDs)
INSERT INTO rfq_items (rfq_id, product_id, qty) VALUES
    (1000, 4, 50),   -- Paracetamol 500mg
    (1000, 1, 30),   -- Amoxicillin 500mg
    (1000, 5, 25),   -- Ibuprofen 400mg
    (1000, 10, 40);  -- Vitamin D3 1000IU

-- ============================================
-- 4. Create RFQ B: 1 successful response (1/5) - status APPROVED
-- ============================================
INSERT INTO request_for_quotation (rfq_id, user_id, created_date, status)
VALUES (1001, 1, CURRENT_DATE - INTERVAL '5 days', 'APPROVED');

-- RFQ B Items
INSERT INTO rfq_items (rfq_id, product_id, qty) VALUES
    (1001, 18, 100),  -- Omeprazole 20mg
    (1001, 13, 80),   -- Metformin 500mg
    (1001, 6, 60);    -- Aspirin 100mg

-- RFQ B Quotation: Successful extraction from شركة الأدوية المتحدة
INSERT INTO rfq_quotation (rfq_id, supplier_id, supplier_name, rfq_number, quotation_date, currency, subtotal, tax, grand_total, delivery_lead_time_days)
VALUES (1001, 101, 'شركة الأدوية المتحدة', 'Q-2026-001', CURRENT_DATE - INTERVAL '2 days', 'EGP', 4500.00, 630.00, 5130.00, 7);

-- Get the quotation ID we just created and insert items
DO $$
DECLARE
    v_quotation_id BIGINT;
BEGIN
    SELECT quotation_id INTO v_quotation_id FROM rfq_quotation WHERE rfq_id = 1001 AND supplier_id = 101;
    
    IF v_quotation_id IS NOT NULL THEN
        INSERT INTO rfq_quotation_item (quotation_id, product_id, product_name, quantity, unit_price, total_price)
        VALUES 
            (v_quotation_id, 18, 'Omeprazole 20mg', 100, 15.00, 1500.00),
            (v_quotation_id, 13, 'Metformin 500mg', 80, 20.00, 1600.00),
            (v_quotation_id, 6, 'Aspirin 100mg', 60, 23.33, 1400.00);
    END IF;
END $$;

-- ============================================
-- 5. Create RFQ C: 2 responses (2/5) - status APPROVED
-- ============================================
INSERT INTO request_for_quotation (rfq_id, user_id, created_date, status)
VALUES (1002, 1, CURRENT_DATE - INTERVAL '7 days', 'APPROVED');

-- RFQ C Items
INSERT INTO rfq_items (rfq_id, product_id, qty) VALUES
    (1002, 11, 200),  -- Vitamin C 1000mg
    (1002, 21, 150),  -- Antiseptic Solution
    (1002, 12, 100),  -- Multivitamin Complex
    (1002, 4, 75),    -- Paracetamol 500mg
    (1002, 1, 45);    -- Amoxicillin 500mg

-- RFQ C Quotation 1: Successful extraction from مؤسسة الصحة الدوائية (BEST QUOTE)
INSERT INTO rfq_quotation (rfq_id, supplier_id, supplier_name, rfq_number, quotation_date, currency, subtotal, tax, grand_total, delivery_lead_time_days)
VALUES (1002, 102, 'مؤسسة الصحة الدوائية', 'HSP-2026-042', CURRENT_DATE - INTERVAL '4 days', 'EGP', 8200.00, 1148.00, 9348.00, 5);

DO $$
DECLARE
    v_quotation_id BIGINT;
BEGIN
    SELECT quotation_id INTO v_quotation_id FROM rfq_quotation WHERE rfq_id = 1002 AND supplier_id = 102;
    
    IF v_quotation_id IS NOT NULL THEN
        INSERT INTO rfq_quotation_item (quotation_id, product_id, product_name, quantity, unit_price, total_price)
        VALUES 
            (v_quotation_id, 11, 'Vitamin C 1000mg', 200, 18.00, 3600.00),
            (v_quotation_id, 21, 'Antiseptic Solution', 150, 12.00, 1800.00),
            (v_quotation_id, 12, 'Multivitamin Complex', 100, 30.00, 3000.00),
            (v_quotation_id, 4, 'Paracetamol 500mg', 75, 10.00, 750.00),
            (v_quotation_id, 1, 'Amoxicillin 500mg', 45, 25.00, 1125.00);
    END IF;
END $$;

-- RFQ C Quotation 2: Partial extraction from شركة النيل للأدوية (higher price, longer lead time)
INSERT INTO rfq_quotation (rfq_id, supplier_id, supplier_name, rfq_number, quotation_date, currency, subtotal, tax, grand_total, delivery_lead_time_days)
VALUES (1002, 103, 'شركة النيل للأدوية', 'NP-Q-2026-118', CURRENT_DATE - INTERVAL '3 days', 'EGP', 9500.00, 1330.00, 10830.00, 10);

DO $$
DECLARE
    v_quotation_id BIGINT;
BEGIN
    SELECT quotation_id INTO v_quotation_id FROM rfq_quotation WHERE rfq_id = 1002 AND supplier_id = 103;
    
    IF v_quotation_id IS NOT NULL THEN
        INSERT INTO rfq_quotation_item (quotation_id, product_id, product_name, quantity, unit_price, total_price)
        VALUES 
            (v_quotation_id, 11, 'Vitamin C 1000mg', 200, 20.00, 4000.00),
            (v_quotation_id, 21, 'Antiseptic Solution', 150, 14.00, 2100.00),
            (v_quotation_id, 12, 'Multivitamin Complex', 100, 35.00, 3500.00);
            -- Note: Only 3 items quoted, missing Paracetamol and Amoxicillin
    END IF;
END $$;

-- ============================================
-- 6. Verify the seed data
-- ============================================
SELECT 
    r.rfq_id,
    r.status,
    r.created_date,
    (SELECT COUNT(*) FROM rfq_items WHERE rfq_id = r.rfq_id) as items_count,
    (SELECT COUNT(*) FROM rfq_quotation WHERE rfq_id = r.rfq_id) as responses_count
FROM request_for_quotation r
WHERE r.rfq_id BETWEEN 1000 AND 1002
ORDER BY r.rfq_id;

-- Show quotation details
SELECT 
    q.quotation_id,
    q.rfq_id,
    q.supplier_name,
    q.grand_total,
    q.delivery_lead_time_days,
    (SELECT COUNT(*) FROM rfq_quotation_item WHERE quotation_id = q.quotation_id) as items_count
FROM rfq_quotation q
WHERE q.rfq_id BETWEEN 1000 AND 1002
ORDER BY q.rfq_id, q.grand_total;

-- Success message
SELECT 'RFQ Test Data Seeded Successfully!' as message;

