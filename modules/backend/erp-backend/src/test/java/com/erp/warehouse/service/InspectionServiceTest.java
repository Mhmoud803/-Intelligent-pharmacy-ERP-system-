package com.erp.warehouse.service;

import com.erp.inventory.entity.Product;
import com.erp.inventory.exception.NotFoundException;
import com.erp.shared.entity.User;
import com.erp.warehouse.domain.GoodsReceipt;
import com.erp.warehouse.domain.GoodsReceiptLine;
import com.erp.warehouse.domain.InspectionRecord;
import com.erp.warehouse.domain.Warehouse;
import com.erp.warehouse.enums.GoodsReceiptStatus;
import com.erp.warehouse.enums.InspectionStatus;
import com.erp.warehouse.exception.InsufficientStockException;
import com.erp.warehouse.exception.InvalidReceiptStateException;
import com.erp.warehouse.repo.GoodsReceiptRepository;
import com.erp.warehouse.repo.InspectionRecordRepository;
import com.erp.inventory.repository.BatchRepository;
import com.erp.inventory.repository.WarehouseStockRepository;
import com.erp.inventory.repository.StockRequestRepository;
import com.erp.inventory.service.StockRequestService;
import com.erp.purchases.repository.PurchaseReturnRepository;
import com.erp.warehouse.repo.StockTransferRepository;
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

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link InspectionService}.
 *
 * <p>This service drives the post-receipt quality workflow. A receipt must be
 * in the {@code BLOCKED} state to be inspected; the decision then transitions it to either:
 * <ul>
 *   <li>{@code PASSED}  → receipt {@code RELEASED}, stock moves from BLOCKED to AVAILABLE</li>
 *   <li>{@code FAILED}  → receipt {@code REJECTED}, BLOCKED stock removed (returned to supplier)</li>
 * </ul>
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("InspectionService")
class InspectionServiceTest {

    @Mock private InspectionRecordRepository inspectionRepository;
    @Mock private GoodsReceiptRepository goodsReceiptRepository;
    @Mock private WarehouseInventoryService inventoryService;
    @Mock private EntityManager entityManager;
    @Mock private BatchRepository batchRepository;
    @Mock private WarehouseStockRepository warehouseStockRepository;
    @Mock private PurchaseReturnRepository purchaseReturnRepository;
    @Mock private StockRequestRepository stockRequestRepository;
    @Mock private StockRequestService stockRequestService;
    @Mock private StockTransferRepository stockTransferRepository;

    @InjectMocks private InspectionService service;

    private Warehouse warehouse;
    private Product product;
    private GoodsReceipt blockedReceipt;
    private UUID warehouseLocationId = UUID.randomUUID();
    private UUID productId1 = UUID.randomUUID();
    private UUID productId2 = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        warehouse = new Warehouse();
        warehouse.setId(1L);
        warehouse.setName("Main");
        warehouse.setLocationId(warehouseLocationId);

        product = new Product();
        product.setId(productId1);
        product.setName("Paracetamol");

        blockedReceipt = new GoodsReceipt();
        blockedReceipt.setId(10L);
        blockedReceipt.setStatus(GoodsReceiptStatus.BLOCKED);
        blockedReceipt.setWarehouse(warehouse);

        GoodsReceiptLine line = new GoodsReceiptLine();
        line.setProduct(product);
        line.setQtyReceived(50);
        line.setGoodsReceipt(blockedReceipt);
        blockedReceipt.getLines().add(line);
    }

    // ════════════════════════════════════════════════════════
    //  Inspection PASSED
    // ════════════════════════════════════════════════════════

    @Nested
    @DisplayName("PASSED (BLOCKED → RELEASED)")
    class InspectionPassed {

        @Test
        @DisplayName("releases stock, flips receipt to RELEASED, and persists the record")
        void releases_whenPassed() {
            when(goodsReceiptRepository.findById(10L)).thenReturn(Optional.of(blockedReceipt));
            when(inspectionRepository.save(any(InspectionRecord.class)))
                    .thenAnswer(inv -> {
                        InspectionRecord r = inv.getArgument(0);
                        r.setId(1L);
                        return r;
                    });

            InspectionRecord result = service.inspectReceipt(10L, InspectionStatus.PASSED, null, "Good quality");

            assertThat(result.getStatus()).isEqualTo(InspectionStatus.PASSED);
            assertThat(result.getNotes()).isEqualTo("Good quality");
            assertThat(result.getInspectedAt()).isNotNull();
            assertThat(result.getGoodsReceipt()).isSameAs(blockedReceipt);

            assertThat(blockedReceipt.getStatus()).isEqualTo(GoodsReceiptStatus.RELEASED);
            assertThat(blockedReceipt.getInspections()).contains(result);

            verify(inventoryService).releaseBlockedStock(productId1, 50, 1L);
            verify(inventoryService, never()).removeBlockedStock(any(UUID.class), anyInt(), anyLong());
            verify(goodsReceiptRepository).save(blockedReceipt);
        }

        @Test
        @DisplayName("releases stock for every receipt line")
        void releasesStockForEveryLine() {
            Product product2 = new Product();
            product2.setId(productId2);
            GoodsReceiptLine line2 = new GoodsReceiptLine();
            line2.setProduct(product2);
            line2.setQtyReceived(30);
            line2.setGoodsReceipt(blockedReceipt);
            blockedReceipt.getLines().add(line2);

            when(goodsReceiptRepository.findById(10L)).thenReturn(Optional.of(blockedReceipt));
            when(inspectionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            service.inspectReceipt(10L, InspectionStatus.PASSED, null, null);

            verify(inventoryService).releaseBlockedStock(productId1, 50, 1L);
            verify(inventoryService).releaseBlockedStock(productId2, 30, 1L);
        }

        @Test
        @DisplayName("resolves inspector via EntityManager when inspectedById is given")
        void resolvesInspector_whenIdGiven() {
            User inspector = new User();
            when(goodsReceiptRepository.findById(10L)).thenReturn(Optional.of(blockedReceipt));
            when(entityManager.find(User.class, 7L)).thenReturn(inspector);
            when(inspectionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            InspectionRecord result = service.inspectReceipt(10L, InspectionStatus.PASSED, 7L, null);

            assertThat(result.getInspectedBy()).isSameAs(inspector);
        }

        @Test
        @DisplayName("does not call EntityManager when inspectedById is null")
        void skipsInspectorLookup_whenIdNull() {
            when(goodsReceiptRepository.findById(10L)).thenReturn(Optional.of(blockedReceipt));
            when(inspectionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            InspectionRecord result = service.inspectReceipt(10L, InspectionStatus.PASSED, null, null);

            assertThat(result.getInspectedBy()).isNull();
            verify(entityManager, never()).find(any(), any());
        }

        @Test
        @DisplayName("propagates InsufficientStockException raised by the inventory service")
        void propagatesInventoryException() {
            when(goodsReceiptRepository.findById(10L)).thenReturn(Optional.of(blockedReceipt));
            doThrow(new InsufficientStockException("mismatch"))
                    .when(inventoryService).releaseBlockedStock(any(UUID.class), anyInt(), anyLong());

            assertThatThrownBy(() -> service.inspectReceipt(10L, InspectionStatus.PASSED, null, null))
                    .isInstanceOf(InsufficientStockException.class)
                    .hasMessageContaining("mismatch");

            verify(inspectionRepository, never()).save(any());
            verify(goodsReceiptRepository, never()).save(any());
        }
    }

    // ════════════════════════════════════════════════════════
    //  Inspection FAILED
    // ════════════════════════════════════════════════════════

    @Nested
    @DisplayName("FAILED (BLOCKED → REJECTED)")
    class InspectionFailed {

        @Test
        @DisplayName("removes blocked stock and flips receipt to REJECTED")
        void rejects_whenFailed() {
            when(goodsReceiptRepository.findById(10L)).thenReturn(Optional.of(blockedReceipt));
            when(inspectionRepository.save(any(InspectionRecord.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            InspectionRecord result = service.inspectReceipt(10L, InspectionStatus.FAILED, null, "Damaged");

            assertThat(result.getStatus()).isEqualTo(InspectionStatus.FAILED);
            assertThat(result.getNotes()).isEqualTo("Damaged");
            assertThat(blockedReceipt.getStatus()).isEqualTo(GoodsReceiptStatus.REJECTED);

            verify(inventoryService).removeBlockedStock(productId1, 50, 1L);
            verify(inventoryService, never()).releaseBlockedStock(any(UUID.class), anyInt(), anyLong());
        }

        @Test
        @DisplayName("removes blocked stock for every receipt line")
        void removesStockForEveryLine() {
            Product product2 = new Product();
            product2.setId(productId2);
            GoodsReceiptLine line2 = new GoodsReceiptLine();
            line2.setProduct(product2);
            line2.setQtyReceived(15);
            line2.setGoodsReceipt(blockedReceipt);
            blockedReceipt.getLines().add(line2);

            when(goodsReceiptRepository.findById(10L)).thenReturn(Optional.of(blockedReceipt));
            when(inspectionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            service.inspectReceipt(10L, InspectionStatus.FAILED, null, null);

            verify(inventoryService).removeBlockedStock(productId1, 50, 1L);
            verify(inventoryService).removeBlockedStock(productId2, 15, 1L);
        }

        @Test
        @DisplayName("persists the InspectionRecord with captured fields")
        void persistsRecord() {
            when(goodsReceiptRepository.findById(10L)).thenReturn(Optional.of(blockedReceipt));
            when(inspectionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            service.inspectReceipt(10L, InspectionStatus.FAILED, null, "expired");

            ArgumentCaptor<InspectionRecord> captor = ArgumentCaptor.forClass(InspectionRecord.class);
            verify(inspectionRepository).save(captor.capture());
            InspectionRecord saved = captor.getValue();

            assertThat(saved.getStatus()).isEqualTo(InspectionStatus.FAILED);
            assertThat(saved.getGoodsReceipt()).isSameAs(blockedReceipt);
            assertThat(saved.getNotes()).isEqualTo("expired");
            assertThat(saved.getInspectedAt()).isNotNull();
        }
    }

    // ════════════════════════════════════════════════════════
    //  Pre-condition failures
    // ════════════════════════════════════════════════════════

    @Nested
    @DisplayName("Error cases")
    class ErrorCases {

        @Test
        @DisplayName("throws InvalidReceiptStateException when receipt is PENDING (not yet BLOCKED)")
        void throws_whenReceiptPending() {
            blockedReceipt.setStatus(GoodsReceiptStatus.PENDING);
            when(goodsReceiptRepository.findById(10L)).thenReturn(Optional.of(blockedReceipt));

            assertThatThrownBy(() ->
                    service.inspectReceipt(10L, InspectionStatus.PASSED, null, null))
                    .isInstanceOf(InvalidReceiptStateException.class)
                    .hasMessageContaining("PENDING")
                    .hasMessageContaining("only BLOCKED");

            verify(inventoryService, never()).releaseBlockedStock(any(UUID.class), anyInt(), anyLong());
            verify(inventoryService, never()).removeBlockedStock(any(UUID.class), anyInt(), anyLong());
            verify(inspectionRepository, never()).save(any());
        }

        @Test
        @DisplayName("throws InvalidReceiptStateException when receipt already RELEASED")
        void throws_whenReceiptReleased() {
            blockedReceipt.setStatus(GoodsReceiptStatus.RELEASED);
            when(goodsReceiptRepository.findById(10L)).thenReturn(Optional.of(blockedReceipt));

            assertThatThrownBy(() ->
                    service.inspectReceipt(10L, InspectionStatus.PASSED, null, null))
                    .isInstanceOf(InvalidReceiptStateException.class);
        }

        @Test
        @DisplayName("throws InvalidReceiptStateException when receipt REJECTED")
        void throws_whenReceiptRejected() {
            blockedReceipt.setStatus(GoodsReceiptStatus.REJECTED);
            when(goodsReceiptRepository.findById(10L)).thenReturn(Optional.of(blockedReceipt));

            assertThatThrownBy(() ->
                    service.inspectReceipt(10L, InspectionStatus.FAILED, null, null))
                    .isInstanceOf(InvalidReceiptStateException.class);
        }

        @Test
        @DisplayName("throws NotFoundException when receipt id is unknown")
        void throws_whenReceiptNotFound() {
            when(goodsReceiptRepository.findById(999L)).thenReturn(Optional.empty());

            assertThatThrownBy(() ->
                    service.inspectReceipt(999L, InspectionStatus.PASSED, null, null))
                    .isInstanceOf(NotFoundException.class)
                    .hasMessageContaining("999");
        }

        @Test
        @DisplayName("throws IllegalArgumentException when decision is PENDING (not a valid verdict)")
        void throws_whenDecisionPending() {
            assertThatThrownBy(() ->
                    service.inspectReceipt(10L, InspectionStatus.PENDING, null, null))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("PASSED or FAILED");

            verify(goodsReceiptRepository, never()).findById(any());
        }
    }
}
