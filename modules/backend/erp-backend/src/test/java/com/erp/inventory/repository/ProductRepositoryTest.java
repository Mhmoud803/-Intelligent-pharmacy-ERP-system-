package com.erp.inventory.repository;

import com.erp.inventory.entity.Batch;
import com.erp.inventory.entity.Location;
import com.erp.inventory.entity.Product;
import com.erp.inventory.entity.StockLevel;
import com.erp.shared.enums.LocationType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
class ProductRepositoryTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private PosProductRepository posProductRepository;

    @Test
    void testPosSearchQueryAndOdooNullQuery() {
        // --- 1. Setup Data ---
        
        Location location = new Location();
        location.setLocationName("Main Pharmacy");
        location.setLocationType(LocationType.PHARMACY);
        location = entityManager.persist(location);

        // Product 1: Panadol with stock
        Product panadol = new Product();
        panadol.setName("Panadol");
        panadol.setBarcode("111111");
        panadol.setOdooProductId(101);
        panadol = entityManager.persist(panadol);

        StockLevel panadolStock = new StockLevel();
        panadolStock.setProduct(panadol);
        panadolStock.setLocation(location);
        panadolStock.setOnHandQuantity(50);
        entityManager.persist(panadolStock);

        // Product 2: Aspirin with zero stock
        Product aspirin = new Product();
        aspirin.setName("Aspirin");
        aspirin.setBarcode("222222");
        aspirin.setOdooProductId(102);
        aspirin = entityManager.persist(aspirin);

        StockLevel aspirinStock = new StockLevel();
        aspirinStock.setProduct(aspirin);
        aspirinStock.setLocation(location);
        aspirinStock.setOnHandQuantity(0);
        entityManager.persist(aspirinStock);

        // Product 3: Unmapped product without an Odoo ID
        Product unmapped = new Product();
        unmapped.setName("Unmapped Product");
        unmapped.setBarcode("333333");
        unmapped.setOdooProductId(null);
        unmapped = entityManager.persist(unmapped);

        entityManager.flush();
        entityManager.clear();

        // --- 2. Test POS Search Query ---
        
        // Find Panadol (case-insensitive)
        Page<PosProductStockProjection> panadolResult = posProductRepository.searchInStockByName("%panadol%", null, PageRequest.of(0, 10));
        
        assertThat(panadolResult.getContent()).hasSize(1);
        assertThat(panadolResult.getContent().get(0).getName()).isEqualTo("Panadol");
        assertThat(panadolResult.getContent().get(0).getAvailableStock()).isEqualTo(50);

        // Verify Aspirin is excluded (zero stock)
        Page<PosProductStockProjection> aspirinResult = posProductRepository.searchInStockByName("%aspirin%", null, PageRequest.of(0, 10));
        
        assertThat(aspirinResult.getContent()).isEmpty();

        // --- 3. Test Odoo Null Query ---
        
        List<Product> nullOdooProducts = productRepository.findByOdooProductIdIsNull();
        
        assertThat(nullOdooProducts).hasSize(1);
        assertThat(nullOdooProducts.get(0).getName()).isEqualTo("Unmapped Product");
    }
}
