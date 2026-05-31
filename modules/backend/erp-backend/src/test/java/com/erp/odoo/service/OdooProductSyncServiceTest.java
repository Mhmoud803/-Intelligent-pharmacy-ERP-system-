package com.erp.odoo.service;

import com.erp.inventory.entity.Product;
import com.erp.inventory.repository.ProductRepository;
import com.erp.odoo.client.OdooClientService;
import com.erp.odoo.exception.OdooRpcException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("OdooProductSyncService")
class OdooProductSyncServiceTest {

    @Mock private OdooClientService odooClient;
    @Mock private ProductRepository productRepository;

    @InjectMocks private OdooProductSyncService odooProductSyncService;

    private Product localMatch;
    private Product localNoBarcode;
    private Product localNoOdooMatch;

    private UUID id1 = UUID.randomUUID();
    private UUID id2 = UUID.randomUUID();
    private UUID id3 = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        localMatch = product(id1, "111222333", null);
        localNoBarcode = product(id2, null, null);
        localNoOdooMatch = product(id3, "999888777", null);
    }

    @Test
    @DisplayName("successful sync updates exactly one local product with Odoo id")
    void syncUnmappedProductsFromOdoo_success_updatesOneProduct() {
        List<Map<String, Object>> odooProducts = List.of(
                Map.of("id", 101, "barcode", "111222333"),
                Map.of("id", 102, "barcode", "000111222")
        );
        when(odooClient.executeCommand(
                eq("product.product"),
                eq("search_read"),
                anyList(),
                any()))
                .thenReturn(odooProducts);
        when(productRepository.findByOdooProductIdIsNull())
                .thenReturn(List.of(localMatch, localNoBarcode, localNoOdooMatch));

        int updated = odooProductSyncService.syncUnmappedProductsFromOdoo();

        assertThat(updated).isEqualTo(1);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Product>> captor = ArgumentCaptor.forClass(List.class);
        verify(productRepository).saveAll(captor.capture());

        List<Product> saved = captor.getValue();
        assertThat(saved).hasSize(1);
        assertThat(saved.getFirst().getId()).isEqualTo(id1);
        assertThat(saved.getFirst().getOdooProductId()).isEqualTo(101);
    }

    @Test
    @DisplayName("Odoo API failure bubbles up and does not modify the database")
    void syncUnmappedProductsFromOdoo_odooFailure_doesNotSave() {
        when(odooClient.executeCommand(
                eq("product.product"),
                eq("search_read"),
                anyList(),
                any()))
                .thenThrow(new OdooRpcException("Odoo unreachable"));

        assertThatThrownBy(() -> odooProductSyncService.syncUnmappedProductsFromOdoo())
                .isInstanceOf(OdooRpcException.class)
                .hasMessageContaining("Odoo unreachable");

        verify(productRepository, never()).saveAll(any());
    }

    private static Product product(UUID id, String barcode, Integer odooProductId) {
        Product product = new Product();
        product.setId(id);
        product.setName("Product-" + id);
        product.setBarcode(barcode);
        product.setOdooProductId(odooProductId);
        return product;
    }
}
