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

import com.erp.warehouse.service.WholeBatchDispatchService;
import com.erp.warehouse.service.WarehouseInventoryService;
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

    @Mock
    private com.erp.warehouse.repo.StockTransferRepository stockTransferRepository;

    @Mock
    private org.springframework.jdbc.core.JdbcTemplate jdbcTemplate;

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

        // Stub jdbcTemplate so the branch-detection check returns WAREHOUSE type (no re-routing)
        java.util.Map<String, Object> locData = new java.util.HashMap<>();
        locData.put("l_type", "WAREHOUSE");
        locData.put("parent_location_id", null);
        when(jdbcTemplate.queryForMap(any(String.class), eq(locationId))).thenReturn(locData);

        // Stub FEFO dispatch
        WholeBatchDispatchService.WholeBatchDispatchResult result =
                new WholeBatchDispatchService.WholeBatchDispatchResult(50, java.util.List.of());
        when(inventoryService.resolveLocationId(mainWarehouse.getId())).thenReturn(locationId);
        when(wholeBatchDispatchService.dispatchWholeBatchesFefo(
                eq(request.getProductId()), any(), eq(locationId), eq(50)))
                .thenReturn(result);

        // When
        fulfillmentService.manualFulfill(100L);

        // Then
        verify(stockTransferRepository, times(1)).save(any());
        assertEquals("FULFILLED", request.getStatus());
        verify(requestRepository, times(1)).saveAndFlush(request);
    }

    @Test
    void testForwardToMainWarehouse_updatesTargetLocation() {
        // Given
        when(requestRepository.findById(100L)).thenReturn(Optional.of(request));
        when(warehouseRepository.findByIsMainWarehouseTrue()).thenReturn(Optional.of(mainWarehouse));

        // When
        fulfillmentService.forwardToMainWarehouse(100L);

        // Then
        assertEquals("PENDING_PURCHASE", request.getStatus());
        
        ArgumentCaptor<InventoryWarehouseRequest> requestCaptor = ArgumentCaptor.forClass(InventoryWarehouseRequest.class);
        verify(requestRepository, times(2)).saveAndFlush(requestCaptor.capture());
        
        InventoryWarehouseRequest newRequest = requestCaptor.getAllValues().get(1);
        assertEquals(request.getProductId(), newRequest.getProductId());
        assertEquals("PENDING", newRequest.getStatus());
        assertEquals(mainWarehouse.getLocationId(), newRequest.getTargetLocationId());
    }
}
