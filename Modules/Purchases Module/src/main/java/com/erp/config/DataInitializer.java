package com.erp.config;

import com.erp.entity.*;
import com.erp.repository.*;
import com.erp.entity.Product;
import com.erp.entity.SupplierProduct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger logger = LoggerFactory.getLogger(DataInitializer.class);
    private final SupplierRepository supplierRepository;
    private final RFQRepository rfqRepository;
    private final RFQItemRepository rfqItemRepository;
    private final PurchaseOrderRepository purchaseOrderRepository;
    private final SupplierQuotationRepository supplierQuotationRepository;
    private final WarehouseRequestRepository warehouseRequestRepository;
    private final ProductRepository productRepository;
    private final SupplierProductRepository supplierProductRepository;
    private final Random random = new Random();

    public DataInitializer(
            SupplierRepository supplierRepository,
            RFQRepository rfqRepository,
            RFQItemRepository rfqItemRepository,
            PurchaseOrderRepository purchaseOrderRepository,
            SupplierQuotationRepository supplierQuotationRepository,
            WarehouseRequestRepository warehouseRequestRepository,
            ProductRepository productRepository,
            SupplierProductRepository supplierProductRepository) {
        this.supplierRepository = supplierRepository;
        this.rfqRepository = rfqRepository;
        this.rfqItemRepository = rfqItemRepository;
        this.purchaseOrderRepository = purchaseOrderRepository;
        this.supplierQuotationRepository = supplierQuotationRepository;
        this.warehouseRequestRepository = warehouseRequestRepository;
        this.productRepository = productRepository;
        this.supplierProductRepository = supplierProductRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        try {
            // Only initialize if database is empty
            if (supplierRepository.count() == 0) {
                logger.info("Database is empty. Initializing sample data...");
                initializeData();
                logger.info("✅ Sample data initialized successfully!");
            } else {
                logger.info("Database already contains data. Checking for RFQ-6...");
                // Always ensure RFQ-6 with responses exists for demo
                ensureRFQ6WithResponses();
            }
        } catch (Exception e) {
            logger.error("❌ Error initializing sample data", e);
            throw new RuntimeException("Failed to initialize sample data", e);
        }
    }

    private void initializeData() {
        // Create Sample Suppliers
        List<Supplier> suppliers = new ArrayList<>();
        
        suppliers.add(createSupplier(
            "شركة النهضة للأدوية",
            "+20 123 456 7890",
            "contact@nahda-pharma.com",
            "مصر",
            new BigDecimal("4.8"),
            "EGP"
        ));

        suppliers.add(createSupplier(
            "الشركة المصرية للتجارة الدوائية",
            "+20 234 567 8901",
            "info@egypt-pharma.com",
            "مصر",
            new BigDecimal("4.5"),
            "EGP"
        ));

        suppliers.add(createSupplier(
            "مجموعة الدلتا الطبية",
            "+20 345 678 9012",
            "sales@delta-medical.com",
            "مصر",
            new BigDecimal("4.6"),
            "EGP"
        ));

        suppliers.add(createSupplier(
            "MediSupply Co",
            "+1 555 123 4567",
            "contact@medisupply.com",
            "USA",
            new BigDecimal("4.7"),
            "USD"
        ));

        suppliers.add(createSupplier(
            "PharmaCare Inc",
            "+1 555 234 5678",
            "info@pharmacare.com",
            "USA",
            new BigDecimal("4.3"),
            "USD"
        ));

        logger.info("Created {} suppliers", suppliers.size());

        // Create Sample Products - Real Pharmacy Medicines
        List<Product> products = new ArrayList<>();
        products.add(createProduct("بانادول أقراص 500 مجم", "Paracetamol 500mg", "GSK مصر", "PAN-500-TAB", 35, 44));
        products.add(createProduct("أوجمنتين شراب 312.5 مجم/5 مل", "Amoxicillin/Clavulanate 312.5mg/5ml", "GSK مصر", "AUG-312-SYR", 65, 82));
        products.add(createProduct("لانتوس إنسولين جلارجين 100 وحدة/مل", "Lantus Insulin Glargine 100U/ml", "سانوفي أفنتيس", "LANT-100-VIAL", 320, 380));
        products.add(createProduct("جلوكوفاج أقراص 500 مجم", "Glucophage Metformin 500mg", "ميرك سيرونو", "GLU-500-TAB", 42, 55));
        products.add(createProduct("كونجستال أقراص", "Congestal Tablets", "نوفارتيس مصر", "CONG-30-TAB", 30, 38));
        products.add(createProduct("نيوروبيون أمبولات 3 مل", "Neurobion Ampoules 3ml", "ميرك سيرونو", "NEU-3ML-AMP", 58, 72));
        products.add(createProduct("فيتامين سي أقراص فوارة 1000 مجم", "Vitamin C Effervescent 1000mg", "باير مصر", "VIT-C-1000-EFF", 12, 15));
        products.add(createProduct("أسبرين أقراص 100 مجم", "Aspirin 100mg Tablets", "باير مصر", "ASP-100-TAB", 9, 12));
        products.add(createProduct("أموكسيسيلين كبسولات 500 مجم", "Amoxicillin Capsules 500mg", "فايزر مصر", "AMX-500-CAP", 28, 35));
        products.add(createProduct("أوميبرازول كبسولات 20 مجم", "Omeprazole Capsules 20mg", "أسترازينيكا", "OME-20-CAP", 45, 58));
        products.add(createProduct("أتينولول أقراص 50 مجم", "Atenolol 50mg Tablets", "أسترازينيكا", "ATE-50-TAB", 22, 28));
        products.add(createProduct("سيمفاستاتين أقراص 20 مجم", "Simvastatin 20mg Tablets", "ميرك سيرونو", "SIM-20-TAB", 38, 48));
        products.add(createProduct("أدفيل أقراص 400 مجم", "Advil Ibuprofen 400mg", "فايزر مصر", "ADV-400-TAB", 18, 25));
        products.add(createProduct("كلاريتين أقراص 10 مجم", "Claritin Loratadine 10mg", "باير مصر", "CLA-10-TAB", 32, 42));
        products.add(createProduct("زيثروماكس كبسولات 500 مجم", "Zithromax Azithromycin 500mg", "فايزر مصر", "ZIT-500-CAP", 85, 110));
        products.add(createProduct("نورفاسك أقراص 5 مجم", "Norvasc Amlodipine 5mg", "فايزر مصر", "NOR-5-TAB", 28, 36));
        products.add(createProduct("ليبيتور أقراص 20 مجم", "Lipitor Atorvastatin 20mg", "فايزر مصر", "LIP-20-TAB", 55, 70));
        products.add(createProduct("بروسبان شراب", "Prospan Syrup", "إنجلهايم", "PRO-SYR-100", 45, 58));
        products.add(createProduct("ديكلوفيناك جل 1%", "Diclofenac Gel 1%", "نوفارتيس مصر", "DIC-1-GEL", 25, 32));
        products.add(createProduct("أوميجا 3 كبسولات 1000 مجم", "Omega 3 Capsules 1000mg", "سولجار", "OMG-1000-CAP", 65, 85));
        
        logger.info("Created {} pharmacy products", products.size());

        // Create Supplier-Product relationships with prices
        for (Product product : products) {
            for (int i = 0; i < Math.min(3, suppliers.size()); i++) {
                Supplier supplier = suppliers.get(i);
                SupplierProduct sp = new SupplierProduct();
                sp.setSupplierId(supplier.getSupplierId().intValue());
                sp.setProductId(product.getProductId().intValue());
                // Price varies by supplier (5-15% discount from selling price)
                int basePrice = product.getSellingPrice();
                int discount = random.nextInt(11) + 5; // 5-15% discount
                sp.setPrice((int)(basePrice * (1 - discount / 100.0)));
                sp.setPackSize(10 + random.nextInt(20)); // 10-30 units per pack
                sp.setMoq(50 + random.nextInt(200)); // 50-250 minimum order
                sp.setLeadTimeDays(2 + random.nextInt(5)); // 2-6 days
                sp.setLastUpdate(LocalDate.now().minusDays(random.nextInt(30)));
                supplierProductRepository.save(sp);
            }
        }
        logger.info("Created supplier-product relationships with pricing");

        // Create Sample RFQs
        List<RFQ> rfqs = new ArrayList<>();
        
        RFQ rfq1 = createRFQ(1L, suppliers.get(0), RFQStatus.PENDING_APPROVAL);
        RFQ rfq2 = createRFQ(1L, suppliers.get(1), RFQStatus.PENDING_APPROVAL);
        RFQ rfq3 = createRFQ(2L, suppliers.get(2), RFQStatus.CONVERTED);
        RFQ rfq4 = createRFQ(2L, null, RFQStatus.DRAFT);
        RFQ rfq5 = createRFQ(1L, suppliers.get(0), RFQStatus.CONVERTED);

        rfqs.add(rfq1);
        rfqs.add(rfq2);
        rfqs.add(rfq3);
        rfqs.add(rfq4);
        rfqs.add(rfq5);

        logger.info("Created {} RFQs", rfqs.size());

        // Add Items to RFQs
        // RFQ 1 - Pending Approval
        addRFQItem(rfq1, 1001L, 1000, new BigDecimal("44.00")); // بانادول أقراص
        addRFQItem(rfq1, 1002L, 500, new BigDecimal("82.00"));  // أوجمنتين شراب

        // RFQ 2 - Pending Approval
        addRFQItem(rfq2, 2001L, 200, new BigDecimal("380.00"));  // إنسولين لانتوس
        addRFQItem(rfq2, 2002L, 800, new BigDecimal("55.00"));  // جلوكوفاج أقراص

        // RFQ 3 - Converted (will create PO)
        addRFQItem(rfq3, 3001L, 1500, new BigDecimal("38.00")); // كونجستال أقراص
        addRFQItem(rfq3, 3002L, 400, new BigDecimal("72.00"));  // نيوروبيون حقن
        addRFQItem(rfq3, 3003L, 1000, new BigDecimal("15.00"));  // فيتامين سي

        // RFQ 4 - Draft (no items yet)
        // No items for draft RFQ

        // RFQ 5 - Converted (will create PO)
        addRFQItem(rfq5, 4001L, 2000, new BigDecimal("12.00")); // أسبرين أقراص

        logger.info("Created RFQ items");

        // Create Purchase Orders for converted RFQs
        createPurchaseOrder(rfq3);
        createPurchaseOrder(rfq5);

        logger.info("Created Purchase Orders");

        // Create RFQ-6 with items for demo responses
        RFQ rfq6 = createRFQ(1L, null, RFQStatus.PENDING_APPROVAL);
        addRFQItem(rfq6, 5001L, 1500, new BigDecimal("25.00"));
        addRFQItem(rfq6, 5002L, 800, new BigDecimal("45.00"));
        logger.info("Created RFQ-6 for demo responses");

        // Create sample supplier quotations for RFQ-6
        // Find suppliers by name to ensure we get the right ones
        Supplier mediSupply = suppliers.stream()
                .filter(s -> s.getSupplierName().contains("MediSupply"))
                .findFirst()
                .orElse(suppliers.size() > 3 ? suppliers.get(3) : null);
        
        Supplier pharmaCare = suppliers.stream()
                .filter(s -> s.getSupplierName().contains("PharmaCare"))
                .findFirst()
                .orElse(suppliers.size() > 4 ? suppliers.get(4) : null);

        if (mediSupply != null && pharmaCare != null) {
            // Create first quotation from MediSupply Co
            SupplierQuotation quotation1 = new SupplierQuotation();
            quotation1.setRfq(rfq6);
            quotation1.setSupplier(mediSupply);
            quotation1.setDelayTime(4.0f);
            quotation1.setTotalAmount(new BigDecimal("15000.00"));
            supplierQuotationRepository.save(quotation1);
            logger.info("Created quotation 1 for RFQ-6 from supplier: " + mediSupply.getSupplierName());

            // Create second quotation from PharmaCare Inc
            SupplierQuotation quotation2 = new SupplierQuotation();
            quotation2.setRfq(rfq6);
            quotation2.setSupplier(pharmaCare);
            quotation2.setDelayTime(5.0f);
            quotation2.setTotalAmount(new BigDecimal("15800.00"));
            supplierQuotationRepository.save(quotation2);
            logger.info("Created quotation 2 for RFQ-6 from supplier: " + pharmaCare.getSupplierName());

            logger.info("✅ Created 2 sample supplier quotations for RFQ-6");
        } else {
            logger.warn("⚠️ Could not create sample quotations for RFQ-6: insufficient suppliers");
        }

        // Print summary
        System.out.println("✅ Sample data initialized successfully!");
        System.out.println("   - Suppliers: " + supplierRepository.count());
        System.out.println("   - RFQs: " + rfqRepository.count());
        System.out.println("   - RFQ Items: " + rfqItemRepository.count());
        System.out.println("   - Purchase Orders: " + purchaseOrderRepository.count());
        System.out.println("   - Supplier Quotations: " + supplierQuotationRepository.count());
    }

    private Supplier createSupplier(String name, String phone, String email, 
                                   String country, BigDecimal rating, String currency) {
        Supplier supplier = new Supplier();
        supplier.setSupplierName(name);
        supplier.setSupplierPhone(phone);
        supplier.setSupplierEmail(email);
        supplier.setCountry(country);
        supplier.setRating(rating);
        supplier.setCurrency(currency);
        supplier.setActiveStatus(SupplierStatus.ACTIVE);
        return supplierRepository.save(supplier);
    }

    private RFQ createRFQ(Long userId, Supplier supplier, RFQStatus status) {
        RFQ rfq = new RFQ();
        rfq.setUserId(userId);
        // Random date between 0-30 days ago
        int daysAgo = random.nextInt(31);
        rfq.setCreatedDate(LocalDate.now().minusDays(daysAgo));
        rfq.setStatus(status);
        rfq.setSupplier(supplier);
        return rfqRepository.save(rfq);
    }

    private void addRFQItem(RFQ rfq, Long productId, Integer qty, BigDecimal unitPrice) {
        // Ensure RFQ exists in database before adding items (foreign key constraint)
        // RFQ must be saved first (done in createRFQ method)
        RFQItem item = new RFQItem();
        item.setRfq(rfq);  // Set parent RFQ reference
        item.setProductId(productId.intValue());
        item.setQty(qty);
        
        // Save item - RFQ must already exist to satisfy foreign key constraint
        rfqItemRepository.save(item);
    }

    private void createPurchaseOrder(RFQ rfq) {
        PurchaseOrder po = new PurchaseOrder();
        po.setRequestedBy(rfq.getUserId().intValue());
        if (rfq.getSupplier() != null) {
            po.setSupplierId(rfq.getSupplier().getSupplierId().intValue());
        }
        // Random date between 0-10 days ago
        int daysAgo = random.nextInt(11);
        po.setOrderDate(LocalDate.now().minusDays(daysAgo));
        po.setStatus(com.erp.enums.PurchaseOrderStatus.CONVERTED);
        purchaseOrderRepository.save(po);
    }

    private Product createProduct(String name, String scientificName, String manufacturer, String sku, int cost, int sellingPrice) {
        Product product = new Product();
        product.setName(name);
        product.setScientificName(scientificName);
        product.setManufacturer(manufacturer);
        product.setSku(sku);
        product.setCost(cost);
        product.setSellingPrice(sellingPrice);
        return productRepository.save(product);
    }

    private void createWarehouseRequest(Integer locationId, Integer supplierId, Integer productId, 
                                        Integer qty, com.erp.enums.WarehouseRequestStatus status) {
        WarehouseRequest request = new WarehouseRequest();
        request.setLocationId(locationId);
        request.setSupplierId(supplierId);
        request.setProductId(productId);
        request.setRequestedQty(qty);
        request.setStatus(status);
        // Random date between 0-30 days ago
        int daysAgo = random.nextInt(31);
        request.setRequestedDate(LocalDate.now().minusDays(daysAgo));
        warehouseRequestRepository.save(request);
    }

    private void ensureRFQ6WithResponses() {
        try {
            // Check if any RFQ already has quotations
            List<RFQ> allRfqs = rfqRepository.findAll();
            RFQ rfqWithResponses = null;
            
            for (RFQ rfq : allRfqs) {
                List<SupplierQuotation> quotations = supplierQuotationRepository.findByRfq_RfqId(rfq.getRfqId());
                if (!quotations.isEmpty()) {
                    rfqWithResponses = rfq;
                    logger.info("Found RFQ-" + rfq.getRfqId() + " with " + quotations.size() + " quotations");
                    break;
                }
            }

            // If no RFQ has responses, create RFQ-6 with responses
            if (rfqWithResponses == null) {
                logger.info("No RFQ with responses found. Creating RFQ-6 for demo...");
                
                // Find or create RFQ-6
                RFQ rfq6 = allRfqs.stream()
                        .filter(rfq -> rfq.getRfqId() == 6L)
                        .findFirst()
                        .orElse(null);

                if (rfq6 == null) {
                    rfq6 = createRFQ(1L, null, RFQStatus.PENDING_APPROVAL);
                    addRFQItem(rfq6, 5001L, 1500, new BigDecimal("25.00"));
                    addRFQItem(rfq6, 5002L, 800, new BigDecimal("45.00"));
                    logger.info("✅ Created RFQ-" + rfq6.getRfqId() + " with items");
                } else {
                    logger.info("Using existing RFQ-" + rfq6.getRfqId());
                }

                // Create quotations for this RFQ
                List<Supplier> allSuppliers = supplierRepository.findAll();
                
                if (allSuppliers.size() >= 2) {
                    // Find or use suppliers
                    Supplier supplier1 = allSuppliers.stream()
                            .filter(s -> s.getSupplierName().contains("MediSupply") || s.getSupplierName().contains("Medi"))
                            .findFirst()
                            .orElse(allSuppliers.get(Math.min(3, allSuppliers.size() - 1)));
                    
                    Supplier supplier2 = allSuppliers.stream()
                            .filter(s -> s.getSupplierName().contains("PharmaCare") || s.getSupplierName().contains("Pharma"))
                            .findFirst()
                            .orElse(allSuppliers.get(Math.min(4, allSuppliers.size() - 1)));

                    // Make sure suppliers are different
                    if (supplier1.getSupplierId().equals(supplier2.getSupplierId()) && allSuppliers.size() > 1) {
                        supplier2 = allSuppliers.get(0).getSupplierId().equals(supplier1.getSupplierId()) 
                                ? allSuppliers.get(1) 
                                : allSuppliers.get(0);
                    }

                    // Check if quotations already exist for this RFQ
                    List<SupplierQuotation> existingQuotations = supplierQuotationRepository.findByRfq_RfqId(rfq6.getRfqId());
                    if (existingQuotations.isEmpty()) {
                        // Create first quotation
                        SupplierQuotation quotation1 = new SupplierQuotation();
                        quotation1.setRfq(rfq6);
                        quotation1.setSupplier(supplier1);
                        quotation1.setDelayTime(4.0f);
                        quotation1.setTotalAmount(new BigDecimal("15000.00"));
                        SupplierQuotation saved1 = supplierQuotationRepository.save(quotation1);
                        logger.info("✅ Created quotation 1 (ID: " + saved1.getQuotationId() + ") for RFQ-" + rfq6.getRfqId() + " from: " + supplier1.getSupplierName() + " - Amount: 15000.00");

                        // Create second quotation
                        SupplierQuotation quotation2 = new SupplierQuotation();
                        quotation2.setRfq(rfq6);
                        quotation2.setSupplier(supplier2);
                        quotation2.setDelayTime(5.0f);
                        quotation2.setTotalAmount(new BigDecimal("15800.00"));
                        SupplierQuotation saved2 = supplierQuotationRepository.save(quotation2);
                        logger.info("✅ Created quotation 2 (ID: " + saved2.getQuotationId() + ") for RFQ-" + rfq6.getRfqId() + " from: " + supplier2.getSupplierName() + " - Amount: 15800.00");

                        logger.info("✅ Created 2 sample supplier quotations for RFQ-" + rfq6.getRfqId());
                        
                        // Verify they were saved
                        List<SupplierQuotation> verify = supplierQuotationRepository.findByRfq_RfqId(rfq6.getRfqId());
                        logger.info("✅ Verified: RFQ-" + rfq6.getRfqId() + " now has " + verify.size() + " quotations in database");
                    } else {
                        logger.info("RFQ-" + rfq6.getRfqId() + " already has " + existingQuotations.size() + " quotations");
                    }
                } else {
                    logger.warn("⚠️ Not enough suppliers to create sample quotations. Found: " + allSuppliers.size());
                }
            } else {
                logger.info("RFQ-" + rfqWithResponses.getRfqId() + " already has responses, skipping creation");
            }
            
            // Ensure warehouse requests exist
            if (warehouseRequestRepository.count() == 0) {
                logger.info("Creating sample warehouse requests...");
                List<Product> existingProducts = productRepository.findAll();
                List<Supplier> existingSuppliers = supplierRepository.findAll();
                
                if (existingProducts.size() >= 5 && existingSuppliers.size() >= 3) {
                    createWarehouseRequest(1, existingSuppliers.get(0).getSupplierId().intValue(), existingProducts.get(0).getProductId().intValue(), 500, com.erp.enums.WarehouseRequestStatus.PENDING);
                    createWarehouseRequest(2, existingSuppliers.get(1).getSupplierId().intValue(), existingProducts.get(1).getProductId().intValue(), 300, com.erp.enums.WarehouseRequestStatus.PENDING);
                    createWarehouseRequest(3, existingSuppliers.get(0).getSupplierId().intValue(), existingProducts.get(2).getProductId().intValue(), 150, com.erp.enums.WarehouseRequestStatus.APPROVED);
                    createWarehouseRequest(4, existingSuppliers.get(2).getSupplierId().intValue(), existingProducts.get(3).getProductId().intValue(), 800, com.erp.enums.WarehouseRequestStatus.APPROVED);
                    createWarehouseRequest(5, existingSuppliers.get(1).getSupplierId().intValue(), existingProducts.get(4).getProductId().intValue(), 1200, com.erp.enums.WarehouseRequestStatus.REJECTED);
                    logger.info("✅ Created sample warehouse requests with real products");
                }
            }
        } catch (Exception e) {
            logger.error("❌ Error ensuring RFQ with responses", e);
            e.printStackTrace();
        }
    }
}
