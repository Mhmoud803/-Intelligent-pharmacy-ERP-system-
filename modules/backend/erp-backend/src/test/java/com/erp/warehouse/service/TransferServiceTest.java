package com.erp.warehouse.service;

import com.erp.inventory.entity.Product;
import com.erp.inventory.exception.NotFoundException;
import com.erp.inventory.repository.ProductRepository;
import com.erp.warehouse.domain.TransferItem;
import com.erp.warehouse.domain.Warehouse;
import com.erp.warehouse.domain.WarehouseTransfer;
import com.erp.warehouse.enums.TransferStatus;
import com.erp.warehouse.exception.InsufficientStockException;
import com.erp.warehouse.exception.InvalidTransferStateException;
import com.erp.warehouse.repo.WarehouseRepository;
import com.erp.warehouse.repo.WarehouseTransferRepository;
import com.erp.warehouse.service.TransferService.TransferItemInput;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransferServiceTest {

    @Mock private WarehouseTransferRepository transferRepository;
    @Mock private WarehouseRepository warehouseRepository;
    @Mock private ProductRepository productRepository;
    @Mock private WarehouseInventoryService inventoryService;
    @Mock private MovementService movementService;
    @Mock private WholeBatchDispatchService wholeBatchDispatchService;

    @InjectMocks private TransferService service;

    private Warehouse source;
    private Warehouse destination;
    private Product product;
    private UUID productId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        source = new Warehouse();
        source.setId(1L);
        source.setName("Source WH");
        source.setLocationId(UUID.randomUUID());

        destination = new Warehouse();
        destination.setId(2L);
        destination.setName("Dest WH");
        destination.setLocationId(UUID.randomUUID());

        product = new Product();
        product.setId(productId);
        product.setName("Paracetamol");
    }

    // ════════════════════════════════════════════════════════
    //  createTransfer
    // ════════════════════════════════════════════════════════

    @Nested
    @DisplayName("createTransfer")
    class CreateTransfer {

        @Test
        @DisplayName("should create transfer when stock available")
        void shouldCreateTransfer_whenStockAvailable() {
            when(warehouseRepository.findById(1L)).thenReturn(Optional.of(source));
            when(warehouseRepository.findById(2L)).thenReturn(Optional.of(destination));
            when(inventoryService.getAvailableStock(productId, 1L)).thenReturn(100);
            when(productRepository.findById(productId)).thenReturn(Optional.of(product));
            when(transferRepository.save(any(WarehouseTransfer.class)))
                    .thenAnswer(inv -> {
                        WarehouseTransfer t = inv.getArgument(0);
                        t.setId(1L);
                        return t;
                    });

            List<TransferItemInput> items = List.of(new TransferItemInput(productId, 50, "BATCH-001"));
            WarehouseTransfer result = service.createTransfer(1L, 2L, items);

            assertNotNull(result);
            assertEquals(TransferStatus.PENDING, result.getStatus());
            assertEquals(50, result.getTotalQuantity());
            assertEquals(1, result.getItems().size());
            assertEquals(source, result.getSourceWarehouse());
            assertEquals(destination, result.getDestinationWarehouse());
        }

        @Test
        @DisplayName("should throw when insufficient stock")
        void shouldThrow_whenInsufficientStock() {
            when(warehouseRepository.findById(1L)).thenReturn(Optional.of(source));
            when(warehouseRepository.findById(2L)).thenReturn(Optional.of(destination));
            when(inventoryService.getAvailableStock(productId, 1L)).thenReturn(10);

            List<TransferItemInput> items = List.of(new TransferItemInput(productId, 50, null));

            assertThrows(InsufficientStockException.class,
                    () -> service.createTransfer(1L, 2L, items));
            verify(transferRepository, never()).save(any());
        }

        @Test
        @DisplayName("should throw when source equals destination")
        void shouldThrow_whenSameWarehouse() {
            List<TransferItemInput> items = List.of(new TransferItemInput(productId, 10, null));

            assertThrows(IllegalArgumentException.class,
                    () -> service.createTransfer(1L, 1L, items));
        }

        @Test
        @DisplayName("should throw when source warehouse not found")
        void shouldThrow_whenSourceNotFound() {
            when(warehouseRepository.findById(99L)).thenReturn(Optional.empty());

            List<TransferItemInput> items = List.of(new TransferItemInput(productId, 10, null));

            assertThrows(Exception.class,
                    () -> service.createTransfer(99L, 2L, items));
        }
    }

    // ════════════════════════════════════════════════════════
    //  dispatchTransfer
    // ════════════════════════════════════════════════════════

    @Nested
    @DisplayName("dispatchTransfer")
    class DispatchTransfer {

        private WarehouseTransfer pendingTransfer;

        @BeforeEach
        void setUp() {
            pendingTransfer = new WarehouseTransfer();
            pendingTransfer.setId(10L);
            pendingTransfer.setStatus(TransferStatus.PENDING);
            pendingTransfer.setSourceWarehouse(source);
            pendingTransfer.setDestinationWarehouse(destination);

            TransferItem item = new TransferItem();
            item.setProduct(product);
            item.setQuantity(50);
            item.setWarehouseTransfer(pendingTransfer);
            pendingTransfer.getItems().add(item);
        }

        @Test
        @DisplayName("should dispatch whole batches via FEFO and record actual quantity")
        void shouldDispatch_andDecreaseStock() {
            when(transferRepository.findById(10L)).thenReturn(Optional.of(pendingTransfer));
            when(transferRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
            when(inventoryService.resolveLocationId(1L)).thenReturn(source.getLocationId());
            when(inventoryService.resolveLocationId(2L)).thenReturn(destination.getLocationId());
            when(wholeBatchDispatchService.dispatchWholeBatchesFefo(
                    eq(productId), eq(source.getLocationId()), eq(destination.getLocationId()), eq(50)))
                    .thenReturn(new WholeBatchDispatchService.WholeBatchDispatchResult(100, List.of("B-1", "B-2")));

            WarehouseTransfer result = service.dispatchTransfer(10L);

            assertEquals(TransferStatus.IN_TRANSIT, result.getStatus());
            assertEquals(100, result.getTotalQuantity());
            assertEquals(100, pendingTransfer.getItems().get(0).getDispatchedQuantity());
            verify(wholeBatchDispatchService).dispatchWholeBatchesFefo(
                    productId, source.getLocationId(), destination.getLocationId(), 50);
            verify(movementService).recordMovement(1L, 2L, productId, 100);
            verify(inventoryService, never()).decreaseAvailableStock(any(), anyInt(), anyLong());
        }

        @Test
        @DisplayName("should throw when transfer not PENDING")
        void shouldThrow_whenNotPending() {
            pendingTransfer.setStatus(TransferStatus.IN_TRANSIT);
            when(transferRepository.findById(10L)).thenReturn(Optional.of(pendingTransfer));

            assertThrows(InvalidTransferStateException.class,
                    () -> service.dispatchTransfer(10L));
            verify(inventoryService, never()).decreaseAvailableStock(any(), anyInt(), anyLong());
        }

        @Test
        @DisplayName("should throw when transfer not found")
        void shouldThrow_whenNotFound() {
            when(transferRepository.findById(999L)).thenReturn(Optional.empty());

            assertThrows(NotFoundException.class,
                    () -> service.dispatchTransfer(999L));
        }
    }

    // ════════════════════════════════════════════════════════
    //  receiveTransfer
    // ════════════════════════════════════════════════════════

    @Nested
    @DisplayName("receiveTransfer")
    class ReceiveTransfer {

        private WarehouseTransfer inTransitTransfer;

        @BeforeEach
        void setUp() {
            inTransitTransfer = new WarehouseTransfer();
            inTransitTransfer.setId(10L);
            inTransitTransfer.setStatus(TransferStatus.IN_TRANSIT);
            inTransitTransfer.setSourceWarehouse(source);
            inTransitTransfer.setDestinationWarehouse(destination);

            TransferItem item = new TransferItem();
            item.setProduct(product);
            item.setQuantity(50);
            item.setWarehouseTransfer(inTransitTransfer);
            inTransitTransfer.getItems().add(item);
        }

        @Test
        @DisplayName("should complete transfer and sync batch-derived stock levels")
        void shouldComplete_andIncreaseStock() {
            inTransitTransfer.getItems().get(0).setDispatchedQuantity(100);
            when(transferRepository.findById(10L)).thenReturn(Optional.of(inTransitTransfer));
            when(transferRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
            when(inventoryService.resolveLocationId(1L)).thenReturn(source.getLocationId());
            when(inventoryService.resolveLocationId(2L)).thenReturn(destination.getLocationId());

            WarehouseTransfer result = service.receiveTransfer(10L);

            assertEquals(TransferStatus.COMPLETED, result.getStatus());
            verify(wholeBatchDispatchService).syncAvailableStockFromBatches(productId, destination.getLocationId());
            verify(wholeBatchDispatchService).syncAvailableStockFromBatches(productId, source.getLocationId());
            verify(inventoryService, never()).increaseAvailableStock(any(), anyInt(), anyLong());
        }

        @Test
        @DisplayName("should throw when transfer not IN_TRANSIT")
        void shouldThrow_whenNotInTransit() {
            inTransitTransfer.setStatus(TransferStatus.PENDING);
            when(transferRepository.findById(10L)).thenReturn(Optional.of(inTransitTransfer));

            assertThrows(InvalidTransferStateException.class,
                    () -> service.receiveTransfer(10L));
            verify(inventoryService, never()).increaseAvailableStock(any(UUID.class), anyInt(), anyLong());
        }
    }

    // ════════════════════════════════════════════════════════
    //  cancelTransfer
    // ════════════════════════════════════════════════════════

    @Nested
    @DisplayName("cancelTransfer")
    class CancelTransfer {

        @Test
        @DisplayName("should cancel PENDING transfer")
        void shouldCancel_whenPending() {
            WarehouseTransfer pending = new WarehouseTransfer();
            pending.setId(10L);
            pending.setStatus(TransferStatus.PENDING);

            when(transferRepository.findById(10L)).thenReturn(Optional.of(pending));
            when(transferRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            WarehouseTransfer result = service.cancelTransfer(10L);

            assertEquals(TransferStatus.CANCELLED, result.getStatus());
        }

        @Test
        @DisplayName("should throw when cancelling IN_TRANSIT transfer")
        void shouldThrow_whenCancellingInTransit() {
            WarehouseTransfer inTransit = new WarehouseTransfer();
            inTransit.setId(10L);
            inTransit.setStatus(TransferStatus.IN_TRANSIT);

            when(transferRepository.findById(10L)).thenReturn(Optional.of(inTransit));

            assertThrows(InvalidTransferStateException.class,
                    () -> service.cancelTransfer(10L));
        }
    }
}
