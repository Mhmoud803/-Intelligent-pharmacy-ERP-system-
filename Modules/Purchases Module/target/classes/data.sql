-- Sample Data for Pharmacy ERP System
-- This file can be used to manually insert sample data
-- Note: The DataInitializer.java class will automatically create this data on first run

-- Sample Suppliers
INSERT INTO supplier (supplier_name, supplier_phone, supplier_email, country, rating, currency, active_status)
VALUES 
    ('شركة النهضة للأدوية', '+20 123 456 7890', 'contact@nahda-pharma.com', 'مصر', 4.8, 'EGP', 'ACTIVE'),
    ('الشركة المصرية للتجارة الدوائية', '+20 234 567 8901', 'info@egypt-pharma.com', 'مصر', 4.5, 'EGP', 'ACTIVE'),
    ('مجموعة الدلتا الطبية', '+20 345 678 9012', 'sales@delta-medical.com', 'مصر', 4.6, 'EGP', 'ACTIVE'),
    ('MediSupply Co', '+1 555 123 4567', 'contact@medisupply.com', 'USA', 4.7, 'USD', 'ACTIVE'),
    ('PharmaCare Inc', '+1 555 234 5678', 'info@pharmacare.com', 'USA', 4.3, 'USD', 'ACTIVE');

-- Note: RFQs and Purchase Orders will be created by the DataInitializer class
-- as they require proper relationships and date handling

