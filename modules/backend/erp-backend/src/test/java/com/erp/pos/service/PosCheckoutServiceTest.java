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
    private UUID locationId = UUID.randomUUID();
    private UUID productId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        location = new Location();
        location.setId(locationId);

        product = new Product();
        product.setId(productId);
        product.setName("Paracetamol 500mg");
        product.setSellingPrice(25);
        product.setOdooProductId(501);

        cart = new CartDTO(List.of(new CartItemDTO(productId, 2)), "CASH", locationId);
    }

    @Test
    @DisplayName("successful checkout saves receipt and triggers Odoo sync")
    void checkout_success_savesReceiptAndSyncsToOdoo() {
        when(locationRepository.findById(locationId)).thenReturn(Optional.of(location));
        when(inventoryIntegrationService.deductForCheckout(eq(cart.items()), eq(locationId)))
                .thenReturn(List.of(new CheckoutDeduction(productId, UUID.randomUUID())));
        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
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
        when(locationRepository.findById(locationId)).thenReturn(Optional.of(location));
        when(inventoryIntegrationService.deductForCheckout(anyList(), eq(locationId)))
                .thenThrow(new InsufficientStockException(
                        "Insufficient stock for product Paracetamol 500mg (id=" + productId + ")"));

        assertThatThrownBy(() -> posCheckoutService.checkout(cart))
                .isInstanceOf(InsufficientStockException.class)
                .hasMessageContaining("Insufficient stock for product");

        verify(saleTransactionRepository, never()).save(any());
        verify(odooPosSyncService, never()).syncReceiptToOdoo(any());
        verify(productRepository, never()).findById(any());
    }

    @Test
    @DisplayName("getAllInvoices returns mapped invoice list sorted by timestamp descending")
    void getAllInvoices_returnsMappedList() {
        SaleTransaction sale1 = new SaleTransaction();
        sale1.setId(1L);
        sale1.setTotalAmount(new BigDecimal("100.00"));
        sale1.setDiscount(BigDecimal.ZERO);
        sale1.setNetAmount(new BigDecimal("100.00"));
        sale1.setTransactionTimestamp(LocalDateTime.of(2026, 5, 24, 10, 0));
        sale1.setLocation(location);
        sale1.setPaymentMethod(com.erp.inventory.enums.PaymentMethod.CASH);
        sale1.setStatus(com.erp.inventory.enums.SaleStatus.COMPLETED);

        com.erp.inventory.entity.SaleTransactionItem item1 = new com.erp.inventory.entity.SaleTransactionItem();
        item1.setId(101L);
        item1.setProduct(product);
        item1.setQuantitySold(4);
        item1.setUnitPrice(new BigDecimal("25.00"));
        item1.setLineTotal(new BigDecimal("100.00"));
        sale1.setItems(List.of(item1));

        SaleTransaction sale2 = new SaleTransaction();
        sale2.setId(2L);
        sale2.setTotalAmount(new BigDecimal("50.00"));
        sale2.setDiscount(BigDecimal.ZERO);
        sale2.setNetAmount(new BigDecimal("50.00"));
        sale2.setTransactionTimestamp(LocalDateTime.of(2026, 5, 24, 11, 0));
        sale2.setLocation(location);
        sale2.setPaymentMethod(com.erp.inventory.enums.PaymentMethod.CASH);
        sale2.setStatus(com.erp.inventory.enums.SaleStatus.COMPLETED);
        sale2.setItems(List.of());

        when(saleTransactionRepository.findByLocationId(any(UUID.class))).thenReturn(List.of(sale1, sale2));

        List<com.erp.pos.dto.PosInvoiceDTO> result = posCheckoutService.getAllInvoices(locationId);

        assertThat(result).hasSize(2);
        // Verify sorting by timestamp descending (sale2 has 11:00, sale1 has 10:00, so sale2 comes first)
        assertThat(result.get(0).saleId()).isEqualTo(2L);
        assertThat(result.get(1).saleId()).isEqualTo(1L);
        assertThat(result.get(1).items()).hasSize(1);
        assertThat(result.get(1).items().get(0).productName()).isEqualTo("Paracetamol 500mg");
    }
}
