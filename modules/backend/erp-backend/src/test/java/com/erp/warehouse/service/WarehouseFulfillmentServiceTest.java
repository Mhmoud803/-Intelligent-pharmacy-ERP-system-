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
import java.util.UUID;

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

    @Mock
    private WholeBatchDispatchService wholeBatchDispatchService;

    @InjectMocks
    private WarehouseFulfillmentService fulfillmentService;

    private Warehouse mainWarehouse;
    private Warehouse destWarehouse;
    private InventoryWarehouseRequest request;
    private UUID locationId = UUID.randomUUID();
    private UUID productId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        mainWarehouse = new Warehouse();
        mainWarehouse.setId(1L);
        mainWarehouse.setName("Main Warehouse");
        mainWarehouse.setIsMainWarehouse(true);
        mainWarehouse.setLocationId(UUID.randomUUID());

        destWarehouse = new Warehouse();
        destWarehouse.setId(2L);
        destWarehouse.setName("Branch 1");
        destWarehouse.setLocationId(locationId);

        request = new InventoryWarehouseRequest();
        request.setId(100L);
        request.setProductId(productId);
        request.setLocationId(locationId);
        request.setSupplierId(99);
        request.setStatus("OPEN");
    }

    @Test
    void testHandleReplenishmentEvent_setsStatusToPending() {
        // Given
        ReplenishmentEvent event = new ReplenishmentEvent(this, 100L);
        when(requestRepository.findById(100L)).thenReturn(Optional.of(request));

        // When
        fulfillmentService.handleReplenishmentEvent(event);

        // Then
        assertEquals("PENDING", request.getStatus());
        verify(requestRepository, times(1)).saveAndFlush(request);
    }

    @Test
    void testManualFulfill_createsTransfer() {
        // Given
        request.setRequestedQty(50);
        when(requestRepository.findById(100L)).thenReturn(Optional.of(request));
        when(warehouseRepository.findByIsMainWarehouseTrue()).thenReturn(Optional.of(mainWarehouse));
        when(warehouseRepository.findByLocationId(locationId)).thenReturn(Optional.of(destWarehouse));

        // When
        fulfillmentService.manualFulfill(100L);

        // Then
        verify(transferService, times(1)).createTransfer(eq(1L), eq(2L), any());
        assertEquals("FULFILLED", request.getStatus());
        verify(requestRepository, times(1)).saveAndFlush(request);
    }

    @Test
    void testManualPurchase_createsPurchaseOrder() {
        // Given
        when(warehouseRepository.findByIsMainWarehouseTrue()).thenReturn(Optional.of(mainWarehouse));

        // When
        fulfillmentService.manualPurchase(productId, 100);

        // Then
        ArgumentCaptor<WarehousePurchaseOrder> poCaptor = ArgumentCaptor.forClass(WarehousePurchaseOrder.class);
        verify(purchaseOrderRepository, times(1)).saveAndFlush(poCaptor.capture());
        
        WarehousePurchaseOrder savedPo = poCaptor.getValue();
        assertEquals(1L, savedPo.getWarehouseId());
        assertEquals(productId, savedPo.getProductId());
        assertEquals(100, savedPo.getRequestedQty());
        assertEquals("OPEN", savedPo.getStatus());
    }
}
