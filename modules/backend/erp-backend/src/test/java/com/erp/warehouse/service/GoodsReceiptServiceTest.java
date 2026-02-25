package com.erp.warehouse.service;

import com.erp.inventory.entity.Product;
import com.erp.inventory.exception.NotFoundException;
import com.erp.inventory.repository.ProductRepository;
import com.erp.purchases.entity.PurchaseOrder;
import com.erp.purchases.entity.PurchaseOrderItem;
import com.erp.purchases.enums.PurchaseOrderStatus;
import com.erp.purchases.repository.PurchaseOrderItemRepository;
import com.erp.warehouse.domain.GoodsReceipt;
import com.erp.warehouse.domain.GoodsReceiptLine;
import com.erp.warehouse.domain.Warehouse;
import com.erp.warehouse.enums.GoodsReceiptStatus;
import com.erp.warehouse.exception.InvalidPurchaseOrderStateException;
import com.erp.warehouse.exception.InvalidReceiptStateException;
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

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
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

    @BeforeEach
    void setUp() {
        warehouse = new Warehouse();
        warehouse.setId(1L);
        warehouse.setName("Main Warehouse");
        warehouse.setLocationId(10);

        approvedPO = new PurchaseOrder();
        approvedPO.setPoId(100L);
        approvedPO.setStatus(PurchaseOrderStatus.APPROVED);
        approvedPO.setSupplierId(5);

        product = new Product();
        product.setId(42);
        product.setName("Paracetamol 500mg");

        poItem = new PurchaseOrderItem();
        poItem.setPoId(100L);
        poItem.setProductId(42);
        poItem.setQuantity(50);
    }

    // ════════════════════════════════════════════════════════
    //  createReceipt
    // ════════════════════════════════════════════════════════

    @Nested
    @DisplayName("createReceipt")
    class CreateReceipt {

        @Test
        @DisplayName("should create receipt when PO is APPROVED")
        void shouldCreateReceipt_whenPOApproved() {
            when(entityManager.find(PurchaseOrder.class, 100L)).thenReturn(approvedPO);
            when(warehouseRepository.findById(1L)).thenReturn(Optional.of(warehouse));
            when(poItemRepository.findByPoId(100L)).thenReturn(List.of(poItem));
            when(productRepository.findById(42)).thenReturn(Optional.of(product));
            when(goodsReceiptRepository.save(any(GoodsReceipt.class)))
                    .thenAnswer(inv -> {
                        GoodsReceipt r = inv.getArgument(0);
                        r.setId(1L);
                        return r;
                    });

            GoodsReceipt result = service.createReceipt(100L, 1L, null);

            assertNotNull(result);
            assertEquals(GoodsReceiptStatus.PENDING, result.getStatus());
            assertEquals(1, result.getLines().size());

            GoodsReceiptLine line = result.getLines().get(0);
            assertEquals(product, line.getProduct());
            assertEquals(50, line.getQtyReceived());
            assertEquals(50, line.getOrderedQuantity());
        }

        @Test
        @DisplayName("should create receipt when PO is COMPLETED")
        void shouldCreateReceipt_whenPOCompleted() {
            approvedPO.setStatus(PurchaseOrderStatus.COMPLETED);

            when(entityManager.find(PurchaseOrder.class, 100L)).thenReturn(approvedPO);
            when(warehouseRepository.findById(1L)).thenReturn(Optional.of(warehouse));
            when(poItemRepository.findByPoId(100L)).thenReturn(List.of(poItem));
            when(productRepository.findById(42)).thenReturn(Optional.of(product));
            when(goodsReceiptRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            GoodsReceipt result = service.createReceipt(100L, 1L, null);

            assertEquals(GoodsReceiptStatus.PENDING, result.getStatus());
            verify(goodsReceiptRepository).save(any(GoodsReceipt.class));
        }

        @Test
        @DisplayName("should throw when PO not found")
        void shouldThrow_whenPONotFound() {
            when(entityManager.find(PurchaseOrder.class, 999L)).thenReturn(null);

            assertThrows(NotFoundException.class,
                    () -> service.createReceipt(999L, 1L, null));
        }

        @Test
        @DisplayName("should throw when PO status is PENDING")
        void shouldThrow_whenPOStatusNotReceivable() {
            approvedPO.setStatus(PurchaseOrderStatus.PENDING);
            when(entityManager.find(PurchaseOrder.class, 100L)).thenReturn(approvedPO);

            assertThrows(InvalidPurchaseOrderStateException.class,
                    () -> service.createReceipt(100L, 1L, null));
        }

        @Test
        @DisplayName("should throw when PO status is CANCELLED")
        void shouldThrow_whenPOCancelled() {
            approvedPO.setStatus(PurchaseOrderStatus.CANCELLED);
            when(entityManager.find(PurchaseOrder.class, 100L)).thenReturn(approvedPO);

            assertThrows(InvalidPurchaseOrderStateException.class,
                    () -> service.createReceipt(100L, 1L, null));
        }

        @Test
        @DisplayName("should throw when warehouse not found")
        void shouldThrow_whenWarehouseNotFound() {
            when(entityManager.find(PurchaseOrder.class, 100L)).thenReturn(approvedPO);
            when(warehouseRepository.findById(99L)).thenReturn(Optional.empty());

            assertThrows(Exception.class,
                    () -> service.createReceipt(100L, 99L, null));
        }

        @Test
        @DisplayName("should throw when PO has no items")
        void shouldThrow_whenPOHasNoItems() {
            when(entityManager.find(PurchaseOrder.class, 100L)).thenReturn(approvedPO);
            when(warehouseRepository.findById(1L)).thenReturn(Optional.of(warehouse));
            when(poItemRepository.findByPoId(100L)).thenReturn(List.of());

            assertThrows(NotFoundException.class,
                    () -> service.createReceipt(100L, 1L, null));
        }
    }

    // ════════════════════════════════════════════════════════
    //  confirmReceipt
    // ════════════════════════════════════════════════════════

    @Nested
    @DisplayName("confirmReceipt")
    class ConfirmReceipt {

        private GoodsReceipt pendingReceipt;

        @BeforeEach
        void setUp() {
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
        @DisplayName("should confirm receipt and block stock")
        void shouldConfirmReceipt_andBlockStock() {
            when(goodsReceiptRepository.findById(10L)).thenReturn(Optional.of(pendingReceipt));
            when(goodsReceiptRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            GoodsReceipt result = service.confirmReceipt(10L);

            assertEquals(GoodsReceiptStatus.BLOCKED, result.getStatus());
            verify(inventoryService).blockStock(42, 50, 1L);
            verify(goodsReceiptRepository).save(pendingReceipt);
        }

        @Test
        @DisplayName("should block stock for every line item")
        void shouldBlockStockForEveryLine() {
            Product product2 = new Product();
            product2.setId(43);
            GoodsReceiptLine line2 = new GoodsReceiptLine();
            line2.setProduct(product2);
            line2.setQtyReceived(30);
            line2.setGoodsReceipt(pendingReceipt);
            pendingReceipt.getLines().add(line2);

            when(goodsReceiptRepository.findById(10L)).thenReturn(Optional.of(pendingReceipt));
            when(goodsReceiptRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            service.confirmReceipt(10L);

            verify(inventoryService).blockStock(42, 50, 1L);
            verify(inventoryService).blockStock(43, 30, 1L);
        }

        @Test
        @DisplayName("should throw when receipt already BLOCKED")
        void shouldThrow_whenAlreadyBlocked() {
            pendingReceipt.setStatus(GoodsReceiptStatus.BLOCKED);
            when(goodsReceiptRepository.findById(10L)).thenReturn(Optional.of(pendingReceipt));

            assertThrows(InvalidReceiptStateException.class,
                    () -> service.confirmReceipt(10L));
            verify(inventoryService, never()).blockStock(anyInt(), anyInt(), anyLong());
        }

        @Test
        @DisplayName("should throw when receipt RELEASED")
        void shouldThrow_whenReleased() {
            pendingReceipt.setStatus(GoodsReceiptStatus.RELEASED);
            when(goodsReceiptRepository.findById(10L)).thenReturn(Optional.of(pendingReceipt));

            assertThrows(InvalidReceiptStateException.class,
                    () -> service.confirmReceipt(10L));
        }

        @Test
        @DisplayName("should throw when receipt not found")
        void shouldThrow_whenNotFound() {
            when(goodsReceiptRepository.findById(999L)).thenReturn(Optional.empty());

            assertThrows(NotFoundException.class,
                    () -> service.confirmReceipt(999L));
        }
    }
}
