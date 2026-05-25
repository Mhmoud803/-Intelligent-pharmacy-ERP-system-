package com.erp.warehouse.service;

import com.erp.inventory.event.ReplenishmentEvent;
import com.erp.inventory.exception.NotFoundException;
import com.erp.warehouse.domain.InventoryWarehouseRequest;
import com.erp.warehouse.domain.Warehouse;
import com.erp.warehouse.domain.WarehousePurchaseOrder;
import com.erp.warehouse.repo.InventoryWarehouseRequestRepository;
import com.erp.warehouse.repo.WarehousePurchaseOrderRepository;
import com.erp.warehouse.repo.WarehouseRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WarehouseFulfillmentServiceTest {

    @Mock
    private InventoryWarehouseRequestRepository requestRepository;

    @Mock
    private WarehouseRepository warehouseRepository;

    @Mock
    private WarehouseInventoryService inventoryService;

    @Mock
    private TransferService transferService;

    @Mock
    private WarehousePurchaseOrderRepository purchaseOrderRepository;

    @InjectMocks
    private WarehouseFulfillmentService fulfillmentService;

    private Warehouse mainWarehouse;
    private Warehouse destWarehouse;
    private InventoryWarehouseRequest request;

    @BeforeEach
    void setUp() {
        mainWarehouse = new Warehouse();
        mainWarehouse.setId(1L);
        mainWarehouse.setName("Main Warehouse");
        mainWarehouse.setIsMainWarehouse(true);

        destWarehouse = new Warehouse();
        destWarehouse.setId(2L);
        destWarehouse.setName("Branch 1");
        destWarehouse.setLocationId(10);

        request = new InventoryWarehouseRequest();
        request.setId(100L);
        request.setProductId(500);
        request.setLocationId(10);
        request.setSupplierId(99);
        request.setStatus("OPEN");
    }

    @Test
    void test1_SufficientStock() {
        // Given: A request for 50 items and warehouse stock is 100.
        request.setRequestedQty(50);
        ReplenishmentEvent event = new ReplenishmentEvent(this, 100L);

        when(requestRepository.findById(100L)).thenReturn(Optional.of(request));
        when(warehouseRepository.findByIsMainWarehouseTrue()).thenReturn(Optional.of(mainWarehouse));
        when(warehouseRepository.findByLocationId(10)).thenReturn(Optional.of(destWarehouse));
        when(inventoryService.getAvailableStock(500, 1L)).thenReturn(100);

        // When: The request is processed.
        fulfillmentService.handleReplenishmentEvent(event);

        // Then: Assert that warehouse stock is deducted (via transfer), request is fulfilled, PO repo is NEVER called.
        verify(transferService, times(1)).createTransfer(eq(1L), eq(2L), any());
        
        assertEquals("APPROVED", request.getStatus());
        verify(requestRepository, times(1)).save(request);

        verify(purchaseOrderRepository, never()).save(any(WarehousePurchaseOrder.class));
    }

    @Test
    void test2_ExactStock() {
        // Given: A request for 50 items and warehouse stock is exactly 50.
        request.setRequestedQty(50);
        ReplenishmentEvent event = new ReplenishmentEvent(this, 100L);

        when(requestRepository.findById(100L)).thenReturn(Optional.of(request));
        when(warehouseRepository.findByIsMainWarehouseTrue()).thenReturn(Optional.of(mainWarehouse));
        when(warehouseRepository.findByLocationId(10)).thenReturn(Optional.of(destWarehouse));
        when(inventoryService.getAvailableStock(500, 1L)).thenReturn(50);

        // When: The request is processed.
        fulfillmentService.handleReplenishmentEvent(event);

        // Then: Assert stock drops to 0 (via transfer dispatch), request fulfilled, no PO.
        verify(transferService, times(1)).createTransfer(eq(1L), eq(2L), any());
        
        assertEquals("APPROVED", request.getStatus());
        verify(requestRepository, times(1)).save(request);

        verify(purchaseOrderRepository, never()).save(any(WarehousePurchaseOrder.class));
    }

    @Test
    void test3_InsufficientStock() {
        // Given: A request for 100 items but warehouse stock is only 20.
        request.setRequestedQty(100);
        ReplenishmentEvent event = new ReplenishmentEvent(this, 100L);

        when(requestRepository.findById(100L)).thenReturn(Optional.of(request));
        when(warehouseRepository.findByIsMainWarehouseTrue()).thenReturn(Optional.of(mainWarehouse));
        when(warehouseRepository.findByLocationId(10)).thenReturn(Optional.of(destWarehouse));
        when(inventoryService.getAvailableStock(500, 1L)).thenReturn(20);

        // When: The request is processed.
        fulfillmentService.handleReplenishmentEvent(event);

        // Then: Assert warehouse stock remains unchanged, request is PENDING_PURCHASE, PO is created.
        verify(transferService, never()).createTransfer(any(), any(), any());
        
        assertEquals("PENDING_PURCHASE", request.getStatus());
        verify(requestRepository, times(1)).save(request);

        ArgumentCaptor<WarehousePurchaseOrder> poCaptor = ArgumentCaptor.forClass(WarehousePurchaseOrder.class);
        verify(purchaseOrderRepository, times(1)).save(poCaptor.capture());
        
        WarehousePurchaseOrder savedPo = poCaptor.getValue();
        assertEquals(1L, savedPo.getWarehouseId());
        assertEquals(500, savedPo.getProductId());
        assertEquals(99, savedPo.getSupplierId());
        assertEquals(100, savedPo.getRequestedQty());
        assertEquals("OPEN", savedPo.getStatus());
    }

    @Test
    void test4_ItemNotFound() {
        // Given: A request for an item ID that does not exist
        request.setRequestedQty(50);
        ReplenishmentEvent event = new ReplenishmentEvent(this, 100L);

        when(requestRepository.findById(100L)).thenReturn(Optional.of(request));
        when(warehouseRepository.findByIsMainWarehouseTrue()).thenReturn(Optional.of(mainWarehouse));
        when(warehouseRepository.findByLocationId(10)).thenReturn(Optional.of(destWarehouse));
        
        // Mock inventoryService to throw exception when item not found
        when(inventoryService.getAvailableStock(500, 1L))
                .thenThrow(new NotFoundException("Product not found: 500"));

        // When/Then: Assert that the service throws an appropriate ItemNotFoundException
        assertThrows(NotFoundException.class, () -> {
            fulfillmentService.handleReplenishmentEvent(event);
        });

        // Verify no stock changes or purchase orders are executed
        verify(transferService, never()).createTransfer(any(), any(), any());
        verify(purchaseOrderRepository, never()).save(any());
        // Verify request status is NOT saved as APPROVED or PENDING_PURCHASE
        verify(requestRepository, never()).save(any());
    }
}
