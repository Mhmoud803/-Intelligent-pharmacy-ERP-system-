package com.erp.purchases.service.po;

import com.erp.pos.service.InventoryIntegrationService;
import com.erp.odoo.service.VendorBillSyncService;
import com.erp.purchases.dto.po.POReceiptDTO;
import com.erp.purchases.dto.po.POReceiptItemDTO;
import com.erp.purchases.dto.po.PurchaseOrderDTO;
import com.erp.purchases.entity.PurchaseOrder;
import com.erp.purchases.enums.PurchaseOrderStatus;
import com.erp.purchases.repository.PurchaseOrderItemRepository;
import com.erp.purchases.repository.PurchaseOrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class PurchaseOrderServiceTest {

    @Mock
    private PurchaseOrderRepository purchaseOrderRepository;

    @Mock
    private PurchaseOrderItemRepository purchaseOrderItemRepository;

    @Mock
    private InventoryIntegrationService inventoryIntegrationService;

    @Mock
    private VendorBillSyncService vendorBillSyncService;

    @InjectMocks
    private PurchaseOrderService purchaseOrderService;

    private PurchaseOrder approvedPo;
    private POReceiptDTO receiptDto;

    @BeforeEach
    void setUp() {
        approvedPo = new PurchaseOrder();
        approvedPo.setPoId(1L);
        approvedPo.setStatus(PurchaseOrderStatus.APPROVED);

        receiptDto = new POReceiptDTO();
        receiptDto.setLocationId(1);
        
        List<POReceiptItemDTO> items = new ArrayList<>();
        POReceiptItemDTO item = new POReceiptItemDTO();
        item.setLineId(10L);
        item.setProductId(101);
        item.setReceivedQuantity(50);
        items.add(item);
        
        receiptDto.setItems(items);
    }

    @Test
    void receivePO_Success_ShouldUpdateInventoryAndTriggerOdooSync() {
        // Arrange
        when(purchaseOrderRepository.findById(1L)).thenReturn(Optional.of(approvedPo));
        when(purchaseOrderItemRepository.findByPoId(1L)).thenReturn(new ArrayList<>());
        when(purchaseOrderRepository.save(any(PurchaseOrder.class))).thenAnswer(i -> i.getArguments()[0]);
        // Also mock the final findById call used to return the mapped DTO
        when(purchaseOrderRepository.findById(1L)).thenReturn(Optional.of(approvedPo));

        // Act
        PurchaseOrderDTO result = purchaseOrderService.receivePO(1L, receiptDto);

        // Assert
        // 1. Verify Inventory was updated
        verify(inventoryIntegrationService, times(1)).addBatchesFromReceipt(receiptDto.getItems(), receiptDto.getLocationId());
        
        // 2. Verify PO status was updated to COMPLETED (the repository custom method was called)
        verify(purchaseOrderRepository, times(1)).updateStatusById(1L, "COMPLETED");

        // 3. Crucial Assertion: Verify Odoo Vendor Bill sync is triggered EXACTLY ONCE
        verify(vendorBillSyncService, times(1)).createVendorBillInOdoo(approvedPo);
        
        assertEquals("COMPLETED", result.getStatus());
    }

    @Test
    void receivePO_InventoryUpdateFails_ShouldRollbackAndNeverTriggerOdooSync() {
        // Arrange
        when(purchaseOrderRepository.findById(1L)).thenReturn(Optional.of(approvedPo));
        
        // Simulate an exception thrown during the inventory update (e.g., invalid batch or location)
        doThrow(new RuntimeException("Invalid batch data")).when(inventoryIntegrationService)
                .addBatchesFromReceipt(anyList(), anyInt());

        // Act & Assert
        Exception exception = assertThrows(RuntimeException.class, () -> {
            purchaseOrderService.receivePO(1L, receiptDto);
        });

        assertEquals("Invalid batch data", exception.getMessage());

        // Crucial Assertion: Verify PO status is NEVER updated
        verify(purchaseOrderRepository, never()).updateStatusById(anyLong(), anyString());

        // Crucial Assertion: Verify Odoo Vendor Bill sync is NEVER called
        verify(vendorBillSyncService, never()).createVendorBillInOdoo(any());
    }
}
