package com.erp.warehouse.service;

import com.erp.inventory.entity.Product;
import com.erp.inventory.exception.NotFoundException;
import com.erp.inventory.repository.ProductRepository;
import com.erp.purchases.entity.PurchaseOrder;
import com.erp.purchases.entity.PurchaseOrderItem;
import com.erp.purchases.enums.PurchaseOrderStatus;
import com.erp.purchases.repository.PurchaseOrderItemRepository;
import com.erp.shared.entity.Supplier;
import com.erp.warehouse.domain.GoodsReceipt;
import com.erp.warehouse.domain.GoodsReceiptLine;
import com.erp.warehouse.domain.Warehouse;
import com.erp.warehouse.enums.GoodsReceiptStatus;
import com.erp.warehouse.exception.InvalidPurchaseOrderStateException;
import com.erp.warehouse.exception.InvalidReceiptStateException;
import com.erp.warehouse.exception.WarehouseNotFoundException;
import com.erp.warehouse.repo.GoodsReceiptRepository;
import com.erp.warehouse.repo.WarehouseRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link GoodsReceiptService}.
 *
 * Covers the two primary state transitions:
 * <ul>
 *   <li>{@code createReceipt}: PO ({@code APPROVED}|{@code COMPLETED}) → Receipt ({@code PENDING})</li>
 *   <li>{@code confirmReceipt}: Receipt ({@code PENDING} → {@code BLOCKED}) with per-line stock quarantine</li>
 * </ul>
 * Note: PO lookup goes through {@link EntityManager#find(Class, Object)}, not a JPA repository.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("GoodsReceiptService")
class GoodsReceiptServiceTest {

    @Mock private GoodsReceiptRepository goodsReceiptRepository;
    @Mock private WarehouseRepository warehouseRepository;
    @Mock private ProductRepository productRepository;
    @Mock private PurchaseOrderItemRepository poItemRepository;
    @Mock private WarehouseInventoryService inventoryService;
    @Mock private EntityManager entityManager;

    @InjectMocks private GoodsReceiptService service;

    private Warehouse warehouse;
    private PurchaseOrder approvedPO;
    private Product product;
    private PurchaseOrderItem poItem;
    private UUID productId = UUID.randomUUID();
    private UUID locationId = UUID.randomUUID();
    private UUID product2Id = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        warehouse = new Warehouse();
        warehouse.setId(1L);
        warehouse.setName("Main Warehouse");
        warehouse.setLocationId(locationId);

        approvedPO = new PurchaseOrder();
        approvedPO.setPoId(100L);
        approvedPO.setStatus(PurchaseOrderStatus.APPROVED);
        approvedPO.setSupplierId(5);

        product = new Product();
        product.setId(productId);
        product.setName("Paracetamol 500mg");

        poItem = new PurchaseOrderItem();
        poItem.setPoId(100L);
        poItem.setProductId(productId);
        poItem.setQuantity(50);
    }

    // ════════════════════════════════════════════════════════
    //  createReceipt
    // ════════════════════════════════════════════════════════

    @Nested
    @DisplayName("createReceipt")
    class CreateReceipt {

        @Test
        @DisplayName("creates PENDING receipt with one line per PO item when PO is APPROVED")
        void createsReceipt_whenPOApproved() {
            when(entityManager.find(PurchaseOrder.class, 100L)).thenReturn(approvedPO);
            when(warehouseRepository.findById(1L)).thenReturn(Optional.of(warehouse));
            when(poItemRepository.findByPoId(100L)).thenReturn(List.of(poItem));
            when(productRepository.findById(productId)).thenReturn(Optional.of(product));
            when(goodsReceiptRepository.save(any(GoodsReceipt.class)))
                    .thenAnswer(inv -> {
                        GoodsReceipt r = inv.getArgument(0);
                        r.setId(1L);
                        return r;
                    });

            GoodsReceipt result = service.createReceipt(100L, 1L, null);

            assertThat(result).isNotNull();
            assertThat(result.getStatus()).isEqualTo(GoodsReceiptStatus.PENDING);
            assertThat(result.getPurchaseOrder()).isSameAs(approvedPO);
            assertThat(result.getWarehouse()).isSameAs(warehouse);
            assertThat(result.getReceivedAt()).isNotNull();

            assertThat(result.getLines()).hasSize(1);
            GoodsReceiptLine line = result.getLines().get(0);
            assertThat(line.getProduct()).isSameAs(product);
            assertThat(line.getQtyReceived()).isEqualTo(50);
            assertThat(line.getOrderedQuantity()).isEqualTo(50);
            assertThat(line.getGoodsReceipt()).isSameAs(result);

            verify(inventoryService, never()).blockStock(any(UUID.class), anyInt(), anyLong());
        }

        @Test
        @DisplayName("creates receipt when PO is COMPLETED (also receivable)")
        void createsReceipt_whenPOCompleted() {
            approvedPO.setStatus(PurchaseOrderStatus.COMPLETED);

            when(entityManager.find(PurchaseOrder.class, 100L)).thenReturn(approvedPO);
            when(warehouseRepository.findById(1L)).thenReturn(Optional.of(warehouse));
            when(poItemRepository.findByPoId(100L)).thenReturn(List.of(poItem));
            when(productRepository.findById(productId)).thenReturn(Optional.of(product));
            when(goodsReceiptRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            GoodsReceipt result = service.createReceipt(100L, 1L, null);

            assertThat(result.getStatus()).isEqualTo(GoodsReceiptStatus.PENDING);
            verify(goodsReceiptRepository).save(any(GoodsReceipt.class));
        }

        @Test
        @DisplayName("creates one receipt line per PO item, preserving quantities")
        void createsOneLinePerItem() {
            PurchaseOrderItem poItem2 = new PurchaseOrderItem();
            poItem2.setPoId(100L);
            poItem2.setProductId(product2Id);
            poItem2.setQuantity(30);

            Product product2 = new Product();
            product2.setId(product2Id);

            when(entityManager.find(PurchaseOrder.class, 100L)).thenReturn(approvedPO);
            when(warehouseRepository.findById(1L)).thenReturn(Optional.of(warehouse));
            when(poItemRepository.findByPoId(100L)).thenReturn(List.of(poItem, poItem2));
            when(productRepository.findById(productId)).thenReturn(Optional.of(product));
            when(productRepository.findById(product2Id)).thenReturn(Optional.of(product2));
            when(goodsReceiptRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            GoodsReceipt result = service.createReceipt(100L, 1L, null);

            assertThat(result.getLines()).hasSize(2);
            assertThat(result.getLines())
                    .extracting(GoodsReceiptLine::getQtyReceived)
                    .containsExactly(50, 30);
            assertThat(result.getLines())
                    .extracting(l -> l.getProduct().getId())
                    .containsExactly(productId, product2Id);
        }

        @Test
        @DisplayName("looks up supplier via EntityManager when PO has supplierId")
        void lookupsSupplier_whenSupplierIdPresent() {
            Supplier supplier = new Supplier();
            when(entityManager.find(PurchaseOrder.class, 100L)).thenReturn(approvedPO);
            when(entityManager.find(Supplier.class, 5L)).thenReturn(supplier);
            when(warehouseRepository.findById(1L)).thenReturn(Optional.of(warehouse));
            when(poItemRepository.findByPoId(100L)).thenReturn(List.of(poItem));
            when(productRepository.findById(productId)).thenReturn(Optional.of(product));
            when(goodsReceiptRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            GoodsReceipt result = service.createReceipt(100L, 1L, null);

            assertThat(result.getSupplier()).isSameAs(supplier);
            verify(entityManager).find(Supplier.class, 5L);
        }

        @Test
        @DisplayName("throws NotFoundException when PO is not found")
        void throws_whenPONotFound() {
            when(entityManager.find(PurchaseOrder.class, 999L)).thenReturn(null);

            assertThatThrownBy(() -> service.createReceipt(999L, 1L, null))
                    .isInstanceOf(NotFoundException.class)
                    .hasMessageContaining("999");

            verify(goodsReceiptRepository, never()).save(any());
            verify(warehouseRepository, never()).findById(any());
        }

        @Test
        @DisplayName("throws InvalidPurchaseOrderStateException when PO status is PENDING")
        void throws_whenPOStatusPending() {
            approvedPO.setStatus(PurchaseOrderStatus.PENDING);
            when(entityManager.find(PurchaseOrder.class, 100L)).thenReturn(approvedPO);

            assertThatThrownBy(() -> service.createReceipt(100L, 1L, null))
                    .isInstanceOf(InvalidPurchaseOrderStateException.class)
                    .hasMessageContaining("PENDING")
                    .hasMessageContaining("APPROVED or COMPLETED");
        }

        @Test
        @DisplayName("throws InvalidPurchaseOrderStateException when PO status is CANCELLED")
        void throws_whenPOCancelled() {
            approvedPO.setStatus(PurchaseOrderStatus.CANCELLED);
            when(entityManager.find(PurchaseOrder.class, 100L)).thenReturn(approvedPO);

            assertThatThrownBy(() -> service.createReceipt(100L, 1L, null))
                    .isInstanceOf(InvalidPurchaseOrderStateException.class);
        }

        @Test
        @DisplayName("throws WarehouseNotFoundException when warehouse is missing")
        void throws_whenWarehouseNotFound() {
            when(entityManager.find(PurchaseOrder.class, 100L)).thenReturn(approvedPO);
            when(warehouseRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.createReceipt(100L, 99L, null))
                    .isInstanceOf(WarehouseNotFoundException.class)
                    .hasMessageContaining("99");

            verify(goodsReceiptRepository, never()).save(any());
        }

        @Test
        @DisplayName("throws NotFoundException when PO has no items")
        void throws_whenPOHasNoItems() {
            when(entityManager.find(PurchaseOrder.class, 100L)).thenReturn(approvedPO);
            when(warehouseRepository.findById(1L)).thenReturn(Optional.of(warehouse));
            when(poItemRepository.findByPoId(100L)).thenReturn(List.of());

            assertThatThrownBy(() -> service.createReceipt(100L, 1L, null))
                    .isInstanceOf(NotFoundException.class)
                    .hasMessageContaining("No items");

            verify(goodsReceiptRepository, never()).save(any());
        }

        @Test
        @DisplayName("throws NotFoundException when a product referenced by a PO item is missing")
        void throws_whenProductNotFound() {
            when(entityManager.find(PurchaseOrder.class, 100L)).thenReturn(approvedPO);
            when(warehouseRepository.findById(1L)).thenReturn(Optional.of(warehouse));
            when(poItemRepository.findByPoId(100L)).thenReturn(List.of(poItem));
            when(productRepository.findById(productId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.createReceipt(100L, 1L, null))
                    .isInstanceOf(NotFoundException.class)
                    .hasMessageContaining("Product");
        }
    }

    // ════════════════════════════════════════════════════════
    //  confirmReceipt  (PENDING → BLOCKED)
    // ════════════════════════════════════════════════════════

    @Nested
    @DisplayName("confirmReceipt (PENDING → BLOCKED)")
    class ConfirmReceipt {

        private GoodsReceipt pendingReceipt;

        @BeforeEach
        void initReceipt() {
            pendingReceipt = new GoodsReceipt();
            pendingReceipt.setId(10L);
            pendingReceipt.setStatus(GoodsReceiptStatus.PENDING);
            pendingReceipt.setWarehouse(warehouse);

            GoodsReceiptLine line = new GoodsReceiptLine();
            line.setProduct(product);
            line.setQtyReceived(50);
            line.setGoodsReceipt(pendingReceipt);
            pendingReceipt.getLines().add(line);
        }

        @Test
        @DisplayName("transitions to BLOCKED and quarantines stock for the single line")
        void transitionsToBlocked_andBlocksStock() {
            when(goodsReceiptRepository.findById(10L)).thenReturn(Optional.of(pendingReceipt));
            when(goodsReceiptRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            GoodsReceipt result = service.confirmReceipt(10L);

            assertThat(result.getStatus()).isEqualTo(GoodsReceiptStatus.BLOCKED);
            verify(inventoryService).blockStock(productId, 50, 1L);

            ArgumentCaptor<GoodsReceipt> captor = ArgumentCaptor.forClass(GoodsReceipt.class);
            verify(goodsReceiptRepository).save(captor.capture());
            assertThat(captor.getValue()).isSameAs(pendingReceipt);
        }

        @Test
        @DisplayName("calls blockStock once per line with that line's qty")
        void blocksStockForEveryLine() {
            Product product2 = new Product();
            product2.setId(product2Id);
            GoodsReceiptLine line2 = new GoodsReceiptLine();
            line2.setProduct(product2);
            line2.setQtyReceived(30);
            line2.setGoodsReceipt(pendingReceipt);
            pendingReceipt.getLines().add(line2);

            when(goodsReceiptRepository.findById(10L)).thenReturn(Optional.of(pendingReceipt));
            when(goodsReceiptRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            service.confirmReceipt(10L);

            verify(inventoryService).blockStock(productId, 50, 1L);
            verify(inventoryService).blockStock(product2Id, 30, 1L);
        }

        @Test
        @DisplayName("throws InvalidReceiptStateException when receipt already BLOCKED and does not re-block")
        void throws_whenAlreadyBlocked() {
            pendingReceipt.setStatus(GoodsReceiptStatus.BLOCKED);
            when(goodsReceiptRepository.findById(10L)).thenReturn(Optional.of(pendingReceipt));

            assertThatThrownBy(() -> service.confirmReceipt(10L))
                    .isInstanceOf(InvalidReceiptStateException.class)
                    .hasMessageContaining("BLOCKED")
                    .hasMessageContaining("only PENDING");

            verify(inventoryService, never()).blockStock(any(UUID.class), anyInt(), anyLong());
            verify(goodsReceiptRepository, never()).save(any());
        }

        @Test
        @DisplayName("throws InvalidReceiptStateException when receipt is RELEASED")
        void throws_whenReleased() {
            pendingReceipt.setStatus(GoodsReceiptStatus.RELEASED);
            when(goodsReceiptRepository.findById(10L)).thenReturn(Optional.of(pendingReceipt));

            assertThatThrownBy(() -> service.confirmReceipt(10L))
                    .isInstanceOf(InvalidReceiptStateException.class);

            verify(inventoryService, never()).blockStock(any(UUID.class), anyInt(), anyLong());
        }

        @Test
        @DisplayName("throws InvalidReceiptStateException when receipt is REJECTED")
        void throws_whenRejected() {
            pendingReceipt.setStatus(GoodsReceiptStatus.REJECTED);
            when(goodsReceiptRepository.findById(10L)).thenReturn(Optional.of(pendingReceipt));

            assertThatThrownBy(() -> service.confirmReceipt(10L))
                    .isInstanceOf(InvalidReceiptStateException.class);
        }

        @Test
        @DisplayName("throws NotFoundException when receipt id is unknown")
        void throws_whenNotFound() {
            when(goodsReceiptRepository.findById(999L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.confirmReceipt(999L))
                    .isInstanceOf(NotFoundException.class)
                    .hasMessageContaining("999");
        }

        @Test
        @DisplayName("propagates InsufficientStockException thrown by the inventory service")
        void propagatesInventoryException() {
            when(goodsReceiptRepository.findById(10L)).thenReturn(Optional.of(pendingReceipt));
            doThrowFrom(inventoryService);

            assertThatThrownBy(() -> service.confirmReceipt(10L))
                    .isInstanceOf(RuntimeException.class)
                    .hasMessageContaining("boom");

            assertThat(pendingReceipt.getStatus())
                    .as("Status should not be flipped to BLOCKED when inventory call fails")
                    .isEqualTo(GoodsReceiptStatus.PENDING);
            verify(goodsReceiptRepository, never()).save(any());
        }

        // helper – keeps the test method above concise
        private void doThrowFrom(WarehouseInventoryService svc) {
            org.mockito.Mockito
                    .doThrow(new RuntimeException("boom"))
                    .when(svc).blockStock(any(UUID.class), anyInt(), anyLong());
        }
    }

    // ════════════════════════════════════════════════════════
    //  Read-only queries
    // ════════════════════════════════════════════════════════

    @Nested
    @DisplayName("Read queries")
    class ReadQueries {

        @Test
        @DisplayName("getById delegates and returns repo result")
        void getByIdDelegates() {
            GoodsReceipt r = new GoodsReceipt();
            r.setId(10L);
            when(goodsReceiptRepository.findById(10L)).thenReturn(Optional.of(r));

            assertThat(service.getById(10L)).isSameAs(r);
        }

        @Test
        @DisplayName("getById throws NotFoundException when missing")
        void getByIdThrows_whenMissing() {
            when(goodsReceiptRepository.findById(999L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.getById(999L))
                    .isInstanceOf(NotFoundException.class);
        }

        @Test
        @DisplayName("getByStatus delegates to the repo")
        void getByStatusDelegates() {
            GoodsReceipt r = new GoodsReceipt();
            when(goodsReceiptRepository.findByStatus(GoodsReceiptStatus.PENDING))
                    .thenReturn(List.of(r));

            assertThat(service.getByStatus(GoodsReceiptStatus.PENDING)).containsExactly(r);
        }

        @Test
        @DisplayName("getByWarehouse delegates to the repo")
        void getByWarehouseDelegates() {
            GoodsReceipt r = new GoodsReceipt();
            when(goodsReceiptRepository.findByWarehouseId(1L)).thenReturn(List.of(r));

            assertThat(service.getByWarehouse(1L)).containsExactly(r);
        }
    }
}
