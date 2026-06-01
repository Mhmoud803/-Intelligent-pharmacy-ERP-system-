package com.erp.pos.service;

import com.erp.inventory.entity.Batch;
import com.erp.inventory.entity.Location;
import com.erp.inventory.entity.Product;
import com.erp.inventory.entity.StockLevel;
import com.erp.inventory.repository.BatchRepository;
import com.erp.inventory.repository.LocationRepository;
import com.erp.inventory.repository.ProductRepository;
import com.erp.inventory.repository.StockLevelRepository;
import com.erp.pos.dto.CartDTO;
import com.erp.pos.dto.CartItemDTO;
import com.erp.pos.dto.ReceiptResponseDTO;
import com.erp.inventory.repository.SaleTransactionRepository;
import com.erp.inventory.entity.SaleTransaction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
public class PosFefoIntegrationTest {

    @Autowired
    private PosCheckoutService posCheckoutService;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private LocationRepository locationRepository;

    @Autowired
    private StockLevelRepository stockLevelRepository;

    @Autowired
    private BatchRepository batchRepository;

    @Autowired
    private SaleTransactionRepository saleTransactionRepository;

    @Autowired
    private EntityManager entityManager;

    private Product testProduct;
    private Location testLocation;
    private Batch batchA;
    private Batch batchB;
    private Batch batchC;

    @BeforeEach
    void setUp() {
        batchRepository.deleteAll();
        stockLevelRepository.deleteAll();
        saleTransactionRepository.deleteAll();
        productRepository.deleteAll();
        locationRepository.deleteAll();

        // 1. Test Setup (Arrange)
        // Persist a dummy Product
        testProduct = new Product();
        testProduct.setId(UUID.randomUUID());
        testProduct.setName("FEFO Test Drug");
        testProduct.setSellingPrice(10);
        testProduct = productRepository.save(testProduct);

        // Persist a Location
        testLocation = new Location();
        testLocation.setId(UUID.randomUUID());
        testLocation.setLocationName("Test Pharmacy Branch");
        testLocation.setLocationType(com.erp.shared.enums.LocationType.BRANCH);
        testLocation = locationRepository.save(testLocation);

        // Persist a StockLevel for this product/location with onHandQuantity = 30
        StockLevel stockLevel = new StockLevel();
        stockLevel.setId(UUID.randomUUID());
        stockLevel.setProduct(testProduct);
        stockLevel.setLocation(testLocation);
        stockLevel.setOnHandQuantity(30);
        stockLevel.setStockType("normal");
        stockLevel.setDispatchMethod("FEFO");
        stockLevelRepository.save(stockLevel);

        // Persist exactly 3 Batch records for this product/location
        // Batch A: quantity = 5, expiryDate = now + 5 days
        batchA = new Batch();
        batchA.setProduct(testProduct);
        batchA.setLocation(testLocation);
        batchA.setBatchNumber("BATCH-A");
        batchA.setQuantity(5);
        batchA.setExpiryDate(LocalDate.now().plusDays(5));
        batchA = batchRepository.save(batchA);

        // Batch B: quantity = 10, expiryDate = now + 10 days
        batchB = new Batch();
        batchB.setProduct(testProduct);
        batchB.setLocation(testLocation);
        batchB.setBatchNumber("BATCH-B");
        batchB.setQuantity(10);
        batchB.setExpiryDate(LocalDate.now().plusDays(10));
        batchB = batchRepository.save(batchB);

        // Batch C: quantity = 15, expiryDate = now + 20 days
        batchC = new Batch();
        batchC.setProduct(testProduct);
        batchC.setLocation(testLocation);
        batchC.setBatchNumber("BATCH-C");
        batchC.setQuantity(15);
        batchC.setExpiryDate(LocalDate.now().plusDays(20));
        batchC = batchRepository.save(batchC);

        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void processCheckout_deductsStockUsingFefoCorrectly() {
        // 2. Test Execution (Act)
        // Create a CheckoutRequestDTO (CartDTO) to sell exactly 12 units
        CartItemDTO itemDTO = new CartItemDTO(testProduct.getId(), 12);
        CartDTO cartDTO = new CartDTO(
                List.of(itemDTO),
                "CASH",
                testLocation.getId()
        );

        ReceiptResponseDTO receipt = posCheckoutService.checkout(cartDTO);
        assertThat(receipt).isNotNull();

        entityManager.flush();
        entityManager.clear();

        // 3. Strict Assertions (Assert)
        
        // 1. FEFO Accuracy:
        Batch updatedBatchA = batchRepository.findById(batchA.getId()).orElseThrow();
        Batch updatedBatchB = batchRepository.findById(batchB.getId()).orElseThrow();
        Batch updatedBatchC = batchRepository.findById(batchC.getId()).orElseThrow();

        // Assert Batch A quantity == 0 (Completely depleted, 5 units taken)
        assertThat(updatedBatchA.getQuantity()).isEqualTo(0);
        // Assert Batch B quantity == 3 (7 units deducted to complete the 12)
        assertThat(updatedBatchB.getQuantity()).isEqualTo(3);
        // Assert Batch C quantity == 15 (Completely untouched)
        assertThat(updatedBatchC.getQuantity()).isEqualTo(15);

        // 2. Cache Synchronization:
        // Fetch the StockLevel and assert onHandQuantity == 18 (30 total - 12 sold)
        StockLevel updatedStockLevel = stockLevelRepository.findByProductIdAndLocationId(testProduct.getId(), testLocation.getId()).orElseThrow();
        assertThat(updatedStockLevel.getOnHandQuantity()).isEqualTo(18);

        // 3. Invoicing Integrity:
        // Assert that SaleTransactionRepository returns exactly 1 new invoice
        List<SaleTransaction> transactions = saleTransactionRepository.findAll();
        assertThat(transactions).hasSize(1);
        SaleTransaction transaction = transactions.get(0);
        
        // Assert that SaleTransactionItem returns exactly 1 line with quantity == 12
        assertThat(transaction.getItems()).hasSize(1);
        assertThat(transaction.getItems().get(0).getQuantitySold()).isEqualTo(12);
    }
}
