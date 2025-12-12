package com.erp.purchases.config;

import com.erp.purchases.repository.SupplierRepository;
import com.erp.shared.entity.Supplier;
import com.erp.shared.enums.SupplierStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

// @Component - Enabled to seed suppliers
@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger logger = LoggerFactory.getLogger(DataInitializer.class);
    private final SupplierRepository supplierRepository;
    private final com.erp.purchases.repository.PurchaseOrderRepository purchaseOrderRepository;
    // Inject service to use the create logic which handles hidden RFQs?
    // Or just manually create POs for simplicity.
    // Service is safer to ensure consistency.
    private final com.erp.purchases.service.PurchaseOrderService purchaseOrderService;

    public DataInitializer(SupplierRepository supplierRepository,
            com.erp.purchases.repository.PurchaseOrderRepository purchaseOrderRepository,
            com.erp.purchases.service.PurchaseOrderService purchaseOrderService) {
        this.supplierRepository = supplierRepository;
        this.purchaseOrderRepository = purchaseOrderRepository;
        this.purchaseOrderService = purchaseOrderService;
    }

    @Override
    @Transactional
    public void run(String... args) {
        try {
            // Fix any enum case issues in existing data
            supplierRepository.fixEnumData();

            // Only initialize if database is empty
            if (supplierRepository.count() == 0) {
                logger.info("Database is empty. Initializing sample data...");
                initializeData();
                logger.info("✅ Sample data initialized successfully!");
            } else {
                logger.info("Database already contains data. Skipping initialization.");
            }

            // Initialize POs if empty
            if (purchaseOrderRepository.count() == 0 && supplierRepository.count() > 0) {
                logger.info("Initializing sample Purchase Orders...");
                // createSamplePOs(); // Disabled to allow clean delete
                logger.info("✅ Sample POs initialized successfully!");
            }
        } catch (Exception e) {
            logger.error("❌ Error initializing sample data", e);
            // Don't throw exception to avoid stopping the app, just log error
        }
    }

    private void initializeData() {
        // Create Sample Suppliers
        List<Supplier> suppliers = new ArrayList<>();

        suppliers.add(createSupplier(
                "شركة فارما مصر",
                "01012345678",
                "info@pharma-egypt.com",
                "Egypt",
                new BigDecimal("4.8"),
                "EGP"));

        suppliers.add(createSupplier(
                "مجموعة ابن سينا للأدوية",
                "01223456789",
                "contact@ibnsina.com",
                "Egypt",
                new BigDecimal("4.9"),
                "EGP"));

        suppliers.add(createSupplier(
                "المتحدة للصيادلة",
                "01134567890",
                "sales@united-pharma.com",
                "Egypt",
                new BigDecimal("4.7"),
                "EGP"));

        suppliers.add(createSupplier(
                "أوفر سيز للأدوية",
                "01545678901",
                "info@overseas.com",
                "Egypt",
                new BigDecimal("4.5"),
                "EGP"));

        suppliers.add(createSupplier(
                "مالتي فارما",
                "01056789012",
                "support@multipharma.com",
                "Egypt",
                new BigDecimal("4.6"),
                "EGP"));

        suppliers.add(createSupplier(
                "رامكو للاستيراد",
                "01267890123",
                "ramco@import.com",
                "Egypt",
                new BigDecimal("4.2"),
                "USD"));

        logger.info("Created {} suppliers", suppliers.size());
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

    private void createSamplePOs() {
        List<Supplier> suppliers = supplierRepository.findAll();
        if (suppliers.isEmpty())
            return;

        // PO 1
        com.erp.purchases.dto.po.CreatePurchaseOrderDTO po1 = new com.erp.purchases.dto.po.CreatePurchaseOrderDTO();
        po1.setSupplierId(suppliers.get(0).getSupplierId().intValue()); // Pharma Egypt
        po1.setExpectedDate(java.time.LocalDate.now().plusDays(5));
        po1.setWarehouse("مستودع العقدة الشمالية");
        po1.setPaymentTerms("آجل 30 يوم");
        po1.setNotes("يرجى التأكد من تاريخ الصلاحية");

        List<com.erp.purchases.dto.po.POItemDTO> items1 = new ArrayList<>();
        items1.add(new com.erp.purchases.dto.po.POItemDTO(1, 100, new BigDecimal("50.00")));
        items1.add(new com.erp.purchases.dto.po.POItemDTO(2, 200, new BigDecimal("30.00")));
        po1.setItems(items1);

        purchaseOrderService.createPO(po1);

        // PO 2
        com.erp.purchases.dto.po.CreatePurchaseOrderDTO po2 = new com.erp.purchases.dto.po.CreatePurchaseOrderDTO();
        po2.setSupplierId(suppliers.get(1).getSupplierId().intValue()); // Ibn Sina
        po2.setExpectedDate(java.time.LocalDate.now().plusDays(3));
        po2.setWarehouse("المخزن الرئيسي");
        po2.setPaymentTerms("نقداً عند الاستلام");
        po2.setNotes("تسليم عاجل");

        List<com.erp.purchases.dto.po.POItemDTO> items2 = new ArrayList<>();
        items2.add(new com.erp.purchases.dto.po.POItemDTO(3, 50, new BigDecimal("120.00")));
        po2.setItems(items2);

        purchaseOrderService.createPO(po2);
    }
}
