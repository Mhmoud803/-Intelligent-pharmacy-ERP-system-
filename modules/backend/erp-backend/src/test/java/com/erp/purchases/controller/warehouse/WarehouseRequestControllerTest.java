package com.erp.purchases.controller.warehouse;

import com.erp.purchases.dto.warehouse.ApproveRequestDTO;
import com.erp.purchases.dto.warehouse.WarehouseRequestDTO;
import com.erp.purchases.service.warehouse.WarehouseRequestService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("WarehouseRequestController — pure unit test")
class WarehouseRequestControllerTest {

    @Mock private WarehouseRequestService service;
    private WarehouseRequestController controller;

    @BeforeEach
    void setUp() {
        controller = new WarehouseRequestController(service);
    }

    private UUID productId = UUID.randomUUID();

    private WarehouseRequestDTO sample(long id, String status) {
        WarehouseRequestDTO dto = new WarehouseRequestDTO();
        dto.setId(id);
        dto.setStatus(status);
        dto.setProductId(productId);
        dto.setProductName("Amoxicillin 500mg");
        dto.setRequestedQty(100);
        return dto;
    }

    @Test
    @DisplayName("GET /api/warehouse-requests → 200 with full list")
    void getAll_returnsList() {
        when(service.getAllRequests())
                .thenReturn(List.of(sample(1, "OPEN"), sample(2, "APPROVED")));

        ResponseEntity<List<WarehouseRequestDTO>> response = controller.getAllRequests();

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody()).hasSize(2);
    }

    @Test
    @DisplayName("GET /api/warehouse-requests/{id} → 200 with single DTO")
    void getById_returnsDto() {
        WarehouseRequestDTO expected = sample(42L, "OPEN");
        when(service.getRequestById(42L)).thenReturn(expected);

        ResponseEntity<WarehouseRequestDTO> response = controller.getRequestById(42L);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody()).isEqualTo(expected);
    }

    @Test
    @DisplayName("POST /api/warehouse-requests/{id}/approve → 200 with approved DTO")
    void approve_returns200() {
        WarehouseRequestDTO approved = sample(42L, "APPROVED");
        when(service.approveRequest(42L)).thenReturn(approved);

        ResponseEntity<WarehouseRequestDTO> response = controller.approveRequest(42L);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody().getStatus()).isEqualTo("APPROVED");
        verify(service).approveRequest(42L);
    }

    @Test
    @DisplayName("POST /api/warehouse-requests/{id}/reject with reason → 200 and forwards payload")
    void reject_withBody_returns200_andForwardsPayload() {
        ApproveRequestDTO reason = new ApproveRequestDTO("out of stock");
        WarehouseRequestDTO rejected = sample(42L, "REJECTED");
        when(service.rejectRequest(eq(42L), any(ApproveRequestDTO.class))).thenReturn(rejected);

        ResponseEntity<WarehouseRequestDTO> response = controller.rejectRequest(42L, reason);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody().getStatus()).isEqualTo("REJECTED");

        ArgumentCaptor<ApproveRequestDTO> captor = ArgumentCaptor.forClass(ApproveRequestDTO.class);
        verify(service).rejectRequest(eq(42L), captor.capture());
        assertThat(captor.getValue().getReason()).isEqualTo("out of stock");
    }

    @Test
    @DisplayName("POST /api/warehouse-requests/{id}/reject with NULL body → uses empty DTO")
    void reject_withNullBody_substitutesEmptyDto() {
        when(service.rejectRequest(eq(42L), any(ApproveRequestDTO.class)))
                .thenReturn(sample(42L, "REJECTED"));

        controller.rejectRequest(42L, null);

        ArgumentCaptor<ApproveRequestDTO> captor = ArgumentCaptor.forClass(ApproveRequestDTO.class);
        verify(service).rejectRequest(eq(42L), captor.capture());
        // Controller must never forward null to the service layer.
        assertThat(captor.getValue()).isNotNull();
        assertThat(captor.getValue().getReason()).isNull();
    }

    @Test
    @DisplayName("POST /api/warehouse-requests/{id}/convert-to-rfq → 200 with DTO and RFQ id")
    void convertToRFQ_returns200() {
        WarehouseRequestDTO converted = sample(42L, "CONVERTED");
        converted.setRfqId(99L);
        when(service.convertToRFQ(42L)).thenReturn(converted);

        ResponseEntity<WarehouseRequestDTO> response = controller.convertToRFQ(42L);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody().getRfqId()).isEqualTo(99L);
        verify(service).convertToRFQ(42L);
    }
}
