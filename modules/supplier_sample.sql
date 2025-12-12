-- Sample Data for Suppliers (Arabic Pharmacy System)

INSERT INTO public.supplier (supplier_name, supplier_phone, supplier_email, country, rating, currency, active_status)
VALUES 
('شركة فارما مصر', '01012345678', 'info@pharma-egypt.com', 'Egypt', 4.8, 'EGP', 'ACTIVE'),
('مجموعة ابن سينا للأدوية', '01223456789', 'contact@ibnsina.com', 'Egypt', 4.9, 'EGP', 'ACTIVE'),
('المتحدة للصيادلة', '01134567890', 'sales@united-pharma.com', 'Egypt', 4.7, 'EGP', 'ACTIVE'),
('أوفر سيز للأدوية', '01545678901', 'info@overseas.com', 'Egypt', 4.5, 'EGP', 'ACTIVE'),
('مالتي فارما', '01056789012', 'support@multipharma.com', 'Egypt', 4.6, 'EGP', 'ACTIVE'),
('رامكو للاستيراد', '01267890123', 'ramco@import.com', 'Egypt', 4.2, 'USD', 'ACTIVE'),
('فارما سكيب', '01178901234', 'info@pharmascape.com', 'Egypt', 4.4, 'EGP', 'INACTIVE'),
('بيو فارما', '01589012345', 'sales@biopharma.com', 'Saudi Arabia', 4.8, 'SAR', 'ACTIVE'),
('الشركة العربية للأدوية', '01090123456', 'contact@arab-pharma.com', 'Egypt', 4.3, 'EGP', 'ACTIVE'),
('فيوتشر فارم', '01201234567', 'future@farm.com', 'Egypt', 4.1, 'EGP', 'ACTIVE');
