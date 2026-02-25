package com.erp.warehouse.service;

import com.erp.inventory.entity.Product;
import com.erp.inventory.exception.NotFoundException;
import com.erp.warehouse.domain.GoodsReceipt;
import com.erp.warehouse.domain.GoodsReceiptLine;
import com.erp.warehouse.domain.InspectionRecord;
import com.erp.warehouse.domain.Warehouse;
import com.erp.warehouse.enums.GoodsReceiptStatus;
import com.erp.warehouse.enums.InspectionStatus;
import com.erp.warehouse.exception.InvalidReceiptStateException;
import com.erp.warehouse.repo.GoodsReceiptRepository;
import com.erp.warehouse.repo.InspectionRecordRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InspectionServiceTest {

    @Mock private InspectionRecordRepository inspectionRepository;
    @Mock private GoodsReceiptRepository goodsReceiptRepository;
    @Mock private WarehouseInventoryService inventoryService;
    @Mock private EntityManager entityManager;

    @InjectMocks private InspectionService service;

    private Warehouse warehouse;
    private Product product;
    private GoodsReceipt blockedReceipt;

    @BeforeEach
    void setUp() {
        warehouse = new Warehouse();
        warehouse.setId(1L);
        warehouse.setName("Main");
        warehouse.setLocationId(10);

        product = new Product();
        product.setId(42);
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
    @DisplayName("Inspection PASSED")
    class InspectionPassed {

        @Test
        @DisplayName("should release stock and set status RELEASED")
        void shouldReleaseStock_whenPassed() {
            when(goodsReceiptRepository.findById(10L)).thenReturn(Optional.of(blockedReceipt));
            when(inspectionRepository.save(any(InspectionRecord.class)))
                    .thenAnswer(inv -> {
                        InspectionRecord r = inv.getArgument(0);
                        r.setId(1L);
                        return r;
                    });

            InspectionRecord result = service.inspectReceipt(10L, InspectionStatus.PASSED, null, "Good quality");

            assertEquals(InspectionStatus.PASSED, result.getStatus());
            assertEquals("Good quality", result.getNotes());
            assertEquals(GoodsReceiptStatus.RELEASED, blockedReceipt.getStatus());

            verify(inventoryService).releaseBlockedStock(42, 50, 1L);
            verify(inventoryService, never()).removeBlockedStock(anyInt(), anyInt(), anyLong());
            verify(goodsReceiptRepository).save(blockedReceipt);
        }

        @Test
        @DisplayName("should release stock for every line")
        void shouldReleaseForEveryLine() {
            Product product2 = new Product();
            product2.setId(43);
            GoodsReceiptLine line2 = new GoodsReceiptLine();
            line2.setProduct(product2);
            line2.setQtyReceived(30);
            line2.setGoodsReceipt(blockedReceipt);
            blockedReceipt.getLines().add(line2);

            when(goodsReceiptRepository.findById(10L)).thenReturn(Optional.of(blockedReceipt));
            when(inspectionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            service.inspectReceipt(10L, InspectionStatus.PASSED, null, null);

            verify(inventoryService).releaseBlockedStock(42, 50, 1L);
            verify(inventoryService).releaseBlockedStock(43, 30, 1L);
        }
    }

    // ════════════════════════════════════════════════════════
    //  Inspection FAILED
    // ════════════════════════════════════════════════════════

    @Nested
    @DisplayName("Inspection FAILED")
    class InspectionFailed {

        @Test
        @DisplayName("should remove blocked stock and set status REJECTED")
        void shouldRejectStock_whenFailed() {
            when(goodsReceiptRepository.findById(10L)).thenReturn(Optional.of(blockedReceipt));
            when(inspectionRepository.save(any(InspectionRecord.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            InspectionRecord result = service.inspectReceipt(10L, InspectionStatus.FAILED, null, "Damaged");

            assertEquals(InspectionStatus.FAILED, result.getStatus());
            assertEquals(GoodsReceiptStatus.REJECTED, blockedReceipt.getStatus());

            verify(inventoryService).removeBlockedStock(42, 50, 1L);
            verify(inventoryService, never()).releaseBlockedStock(anyInt(), anyInt(), anyLong());
        }
    }

    // ════════════════════════════════════════════════════════
    //  Error cases
    // ════════════════════════════════════════════════════════

    @Nested
    @DisplayName("Error cases")
    class ErrorCases {

        @Test
        @DisplayName("should throw when receipt not BLOCKED")
        void shouldThrow_whenNotBlocked() {
            blockedReceipt.setStatus(GoodsReceiptStatus.PENDING);
            when(goodsReceiptRepository.findById(10L)).thenReturn(Optional.of(blockedReceipt));

            assertThrows(InvalidReceiptStateException.class,
                    () -> service.inspectReceipt(10L, InspectionStatus.PASSED, null, null));
            verify(inventoryService, never()).releaseBlockedStock(anyInt(), anyInt(), anyLong());
        }

        @Test
        @DisplayName("should throw when receipt already RELEASED")
        void shouldThrow_whenAlreadyReleased() {
            blockedReceipt.setStatus(GoodsReceiptStatus.RELEASED);
            when(goodsReceiptRepository.findById(10L)).thenReturn(Optional.of(blockedReceipt));

            assertThrows(InvalidReceiptStateException.class,
                    () -> service.inspectReceipt(10L, InspectionStatus.PASSED, null, null));
        }

        @Test
        @DisplayName("should throw when receipt not found")
        void shouldThrow_whenNotFound() {
            when(goodsReceiptRepository.findById(999L)).thenReturn(Optional.empty());

            assertThrows(NotFoundException.class,
                    () -> service.inspectReceipt(999L, InspectionStatus.PASSED, null, null));
        }

        @Test
        @DisplayName("should throw when decision is PENDING")
        void shouldThrow_whenDecisionPending() {
            assertThrows(IllegalArgumentException.class,
                    () -> service.inspectReceipt(10L, InspectionStatus.PENDING, null, null));
        }
    }
}
