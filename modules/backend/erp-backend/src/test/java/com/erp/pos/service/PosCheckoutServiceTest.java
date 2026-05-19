package com.erp.pos.service;

import com.erp.inventory.entity.Location;
import com.erp.inventory.entity.Product;
import com.erp.inventory.entity.SaleTransaction;
import com.erp.inventory.repository.LocationRepository;
import com.erp.inventory.repository.ProductRepository;
import com.erp.inventory.repository.SaleTransactionRepository;
import com.erp.odoo.model.Receipt;
import com.erp.odoo.service.OdooPosSyncService;
import com.erp.pos.dto.CartDTO;
import com.erp.pos.dto.CartItemDTO;
import com.erp.pos.dto.ReceiptResponseDTO;
import com.erp.warehouse.exception.InsufficientStockException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("PosCheckoutService")
class PosCheckoutServiceTest {

    @Mock private SaleTransactionRepository saleTransactionRepository;
    @Mock private ProductRepository productRepository;
    @Mock private LocationRepository locationRepository;
    @Mock private InventoryIntegrationService inventoryIntegrationService;
    @Mock private OdooPosSyncService odooPosSyncService;

    @InjectMocks private PosCheckoutServiceImpl posCheckoutService;

    private Location location;
    private Product product;
    private CartDTO cart;

    @BeforeEach
    void setUp() {
        location = new Location();
        location.setId(1);

        product = new Product();
        product.setId(10);
        product.setName("Paracetamol 500mg");
        product.setSellingPrice(25);
        product.setOdooProductId(501);

        cart = new CartDTO(List.of(new CartItemDTO(10, 2)), "CASH");
    }

    @Test
    @DisplayName("successful checkout saves receipt and triggers Odoo sync")
    void checkout_success_savesReceiptAndSyncsToOdoo() {
        when(locationRepository.findAll()).thenReturn(List.of(location));
        when(inventoryIntegrationService.deductForCheckout(eq(cart.items()), eq(1)))
                .thenReturn(List.of(new CheckoutDeduction(10, 100)));
        when(productRepository.findById(10)).thenReturn(Optional.of(product));
        when(saleTransactionRepository.save(any(SaleTransaction.class))).thenAnswer(invocation -> {
            SaleTransaction sale = invocation.getArgument(0);
            sale.setId(42L);
            sale.setTransactionTimestamp(LocalDateTime.of(2026, 5, 19, 12, 0));
            return sale;
        });

        ReceiptResponseDTO response = posCheckoutService.checkout(cart);

        assertThat(response.receiptId()).isEqualTo(42L);
        assertThat(response.totalAmount()).isEqualByComparingTo(new BigDecimal("50.00"));

        ArgumentCaptor<SaleTransaction> saleCaptor = ArgumentCaptor.forClass(SaleTransaction.class);
        verify(saleTransactionRepository).save(saleCaptor.capture());
        assertThat(saleCaptor.getValue().getItems()).hasSize(1);
        assertThat(saleCaptor.getValue().getNetAmount()).isEqualByComparingTo(new BigDecimal("50.00"));

        ArgumentCaptor<Receipt> receiptCaptor = ArgumentCaptor.forClass(Receipt.class);
        verify(odooPosSyncService).syncReceiptToOdoo(receiptCaptor.capture());
        Receipt odooReceipt = receiptCaptor.getValue();
        assertThat(odooReceipt.getLocalSaleId()).isEqualTo(42L);
        assertThat(odooReceipt.getLines()).hasSize(1);
        assertThat(odooReceipt.getLines().getFirst().getOdooProductId()).isEqualTo(501);
    }

    @Test
    @DisplayName("insufficient stock does not save receipt or call Odoo sync")
    void checkout_insufficientStock_doesNotSaveOrSync() {
        when(locationRepository.findAll()).thenReturn(List.of(location));
        when(inventoryIntegrationService.deductForCheckout(anyList(), eq(1)))
                .thenThrow(new InsufficientStockException(
                        "Insufficient stock for product Paracetamol 500mg (id=10)"));

        assertThatThrownBy(() -> posCheckoutService.checkout(cart))
                .isInstanceOf(InsufficientStockException.class)
                .hasMessageContaining("Insufficient stock for product");

        verify(saleTransactionRepository, never()).save(any());
        verify(odooPosSyncService, never()).syncReceiptToOdoo(any());
        verify(productRepository, never()).findById(any());
    }
}
