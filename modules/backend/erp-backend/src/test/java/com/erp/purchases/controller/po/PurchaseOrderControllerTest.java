package com.erp.purchases.controller.po;

import com.erp.purchases.dto.po.PurchaseOrderDTO;
import com.erp.purchases.service.po.PurchaseOrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("PurchaseOrderController — pure unit test")
class PurchaseOrderControllerTest {

    @Mock private PurchaseOrderService purchaseOrderService;
    private PurchaseOrderController controller;

    @BeforeEach
    void setUp() {
        controller = new PurchaseOrderController(purchaseOrderService);
    }

    private PurchaseOrderDTO samplePO(long id, String status) {
        PurchaseOrderDTO dto = new PurchaseOrderDTO();
        dto.setPoId(id);
        dto.setPoNumber("PO-" + id);
        dto.setOrderDate(LocalDate.now());
        dto.setStatus(status);
        dto.setSupplierId(1);
        return dto;
    }

    @Test
    @DisplayName("GET /api/purchase-orders → 200 with all POs")
    void listAll_returnsList() {
        when(purchaseOrderService.getAllPurchaseOrders())
                .thenReturn(List.of(samplePO(1, "APPROVED"), samplePO(2, "PENDING")));

        ResponseEntity<List<PurchaseOrderDTO>> response = controller.getAllPurchaseOrders();

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody()).hasSize(2);
    }

    @Test
    @DisplayName("GET /api/purchase-orders/receivable → 200 with receivable POs only")
    void listReceivable_returnsList() {
        when(purchaseOrderService.getReceivablePurchaseOrders())
                .thenReturn(List.of(samplePO(3, "APPROVED")));

        ResponseEntity<List<PurchaseOrderDTO>> response = controller.getReceivablePurchaseOrders();

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody()).hasSize(1);
        assertThat(response.getBody().get(0).getPoId()).isEqualTo(3L);
    }

    @Test
    @DisplayName("GET /api/purchase-orders/{id} → 200 with single PO")
    void getOne_returnsDto() {
        PurchaseOrderDTO expected = samplePO(42L, "APPROVED");
        when(purchaseOrderService.getPurchaseOrderById(42L)).thenReturn(expected);

        ResponseEntity<PurchaseOrderDTO> response = controller.getPurchaseOrderById(42L);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody()).isEqualTo(expected);
    }

    @Test
    @DisplayName("POST /api/purchase-orders/{id}/approve → 200 with approved PO")
    void approve_returns200() {
        PurchaseOrderDTO approved = samplePO(42L, "APPROVED");
        when(purchaseOrderService.approvePurchaseOrder(42L)).thenReturn(approved);

        ResponseEntity<PurchaseOrderDTO> response = controller.approvePurchaseOrder(42L);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody().getStatus()).isEqualTo("APPROVED");
        verify(purchaseOrderService).approvePurchaseOrder(42L);
    }

    @Test
    @DisplayName("POST /api/purchase-orders/{id}/cancel → 200 with cancelled PO")
    void cancel_returns200() {
        PurchaseOrderDTO cancelled = samplePO(42L, "CANCELLED");
        when(purchaseOrderService.cancelPurchaseOrder(42L)).thenReturn(cancelled);

        ResponseEntity<PurchaseOrderDTO> response = controller.cancelPurchaseOrder(42L);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody().getStatus()).isEqualTo("CANCELLED");
        verify(purchaseOrderService).cancelPurchaseOrder(42L);
    }
}
