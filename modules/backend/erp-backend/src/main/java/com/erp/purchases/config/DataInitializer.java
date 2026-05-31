package com.erp.purchases.config;

import com.erp.purchases.entity.*;
import com.erp.purchases.enums.PurchaseOrderStatus;
import com.erp.purchases.repository.*;
import com.erp.shared.entity.Supplier;
import com.erp.shared.enums.RFQStatus;
import com.erp.shared.enums.SupplierStatus;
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

// @Component - Disabled for now (database schema issues with custom ENUMs)
public class DataInitializer implements CommandLineRunner {

    private static final Logger logger = LoggerFactory.getLogger(DataInitializer.class);
    private final SupplierRepository supplierRepository;
    private final RFQRepository rfqRepository;
    private final RFQItemRepository rfqItemRepository;
    private final PurchaseOrderRepository purchaseOrderRepository;
    private final Random random = new Random();

    public DataInitializer(
            SupplierRepository supplierRepository,
            RFQRepository rfqRepository,
            RFQItemRepository rfqItemRepository,
            PurchaseOrderRepository purchaseOrderRepository) {
        this.supplierRepository = supplierRepository;
        this.rfqRepository = rfqRepository;
        this.rfqItemRepository = rfqItemRepository;
        this.purchaseOrderRepository = purchaseOrderRepository;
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
                logger.info("Database already contains data. Skipping initialization.");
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

        // Print summary
        System.out.println("✅ Sample data initialized successfully!");
        System.out.println("   - Suppliers: " + supplierRepository.count());
        System.out.println("   - RFQs: " + rfqRepository.count());
        System.out.println("   - RFQ Items: " + rfqItemRepository.count());
        System.out.println("   - Purchase Orders: " + purchaseOrderRepository.count());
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
        // Note: supplier removed from RFQ entity as it doesn't exist in database
        return rfqRepository.save(rfq);
    }

    private void addRFQItem(RFQ rfq, Long productId, Integer qty, BigDecimal unitPrice) {
        // Ensure RFQ exists in database before adding items (foreign key constraint)
        // RFQ must be saved first (done in createRFQ method)
        RFQItem item = new RFQItem();
        item.setRfq(rfq);  // Set parent RFQ reference
        item.setProductId(new java.util.UUID(0L, productId));
        item.setQty(qty);
        
        // Save item - RFQ must already exist to satisfy foreign key constraint
        rfqItemRepository.save(item);
    }

    private void createPurchaseOrder(RFQ rfq) {
        // Note: supplier removed from RFQ, PO won't have supplier reference
        // Random date between 0-10 days ago
        int daysAgo = random.nextInt(11);
        LocalDate orderDate = LocalDate.now().minusDays(daysAgo);
        
        // Use native query for PostgreSQL enum type (CONVERTED maps to "APPROVED" in DB)
        purchaseOrderRepository.insertPO(
                null,                                           // poNumber
                orderDate,
                null,                                           // expectedDate
                null,                                           // supplierId
                rfq.getUserId() != null ? rfq.getUserId().intValue() : null,  // requestedBy
                "APPROVED",                                     // status - CONVERTED maps to APPROVED in DB
                null,                                           // totalAmount
                rfq.getRfqId()                                  // rfqId
        );
    }
}
