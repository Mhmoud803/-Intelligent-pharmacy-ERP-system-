package com.erp.purchases.controller.rfq;

import com.erp.purchases.dto.rfq.CreateRFQRequest;
import com.erp.purchases.dto.rfq.PODTO;
import com.erp.purchases.dto.rfq.RFQDTO;
import com.erp.purchases.dto.rfq.RFQItemCreateRequest;
import com.erp.purchases.dto.rfq.RFQItemDTO;
import com.erp.purchases.dto.rfq.RFQItemUpdateRequest;
import com.erp.purchases.dto.rfq.RFQRecommendationRequestDTO;
import com.erp.purchases.dto.supplier.SupplierRecommendationResponseDTO;
import com.erp.purchases.service.rfq.RFQService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Pure Mockito unit tests for {@link RFQController}.
 * Service layer is fully mocked; no Spring context.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("RFQController — pure unit test")
class RFQControllerTest {

    @Mock private RFQService rfqService;
    private RFQController controller;

    @BeforeEach
    void setUp() {
        controller = new RFQController(rfqService);
    }

    // ------------------------------------------------------------------ CREATE

    @Test
    @DisplayName("POST /api/rfq → 201 created with forwarded user + supplier ids")
    void createRFQ_returns201_andForwardsBody() {
        CreateRFQRequest request = new CreateRFQRequest(1L, List.of(99L));
        RFQDTO expected = new RFQDTO();
        expected.setRfqId(10L);
        expected.setUserId(1L);
        when(rfqService.createRFQ(any(CreateRFQRequest.class))).thenReturn(expected);

        ResponseEntity<RFQDTO> response = controller.createRFQ(request);

        assertThat(response.getStatusCode().value()).isEqualTo(201);
        assertThat(response.getBody()).isEqualTo(expected);

        ArgumentCaptor<CreateRFQRequest> captor = ArgumentCaptor.forClass(CreateRFQRequest.class);
        verify(rfqService).createRFQ(captor.capture());
        assertThat(captor.getValue().getUserId()).isEqualTo(1L);
        assertThat(captor.getValue().getSupplierIds()).containsExactly(99L);
    }

    // -------------------------------------------------------------------- READ

    @Test
    @DisplayName("GET /api/rfq → 200 with list body")
    void getAllRFQs_returnsList() {
        RFQDTO r1 = new RFQDTO();
        r1.setRfqId(1L);
        when(rfqService.getAllRFQs()).thenReturn(List.of(r1));

        ResponseEntity<List<RFQDTO>> response = controller.getAllRFQs();

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody()).containsExactly(r1);
    }

    @Test
    @DisplayName("GET /api/rfq/{id} → 200 with RFQ details")
    void getRFQById_returnsDto() {
        RFQDTO expected = new RFQDTO();
        expected.setRfqId(42L);
        when(rfqService.getRFQById(42L)).thenReturn(expected);

        ResponseEntity<RFQDTO> response = controller.getRFQById(42L);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody().getRfqId()).isEqualTo(42L);
    }

    // ------------------------------------------------------------------ ITEMS

    @Test
    @DisplayName("POST /api/rfq/{id}/items → 201 with created item DTO")
    void addItemToRFQ_returns201() {
        UUID productId = UUID.randomUUID();
        RFQItemCreateRequest request = new RFQItemCreateRequest(
                productId, 100, new BigDecimal("12.50"));
        RFQItemDTO item = new RFQItemDTO();
        item.setRfqItemId(1L);
        when(rfqService.addItemToRFQ(eq(42L), any(RFQItemCreateRequest.class)))
                .thenReturn(item);

        ResponseEntity<RFQItemDTO> response = controller.addItemToRFQ(42L, request);

        assertThat(response.getStatusCode().value()).isEqualTo(201);
        assertThat(response.getBody()).isEqualTo(item);
    }

    @Test
    @DisplayName("PUT /api/rfq/items/{itemId} → 200 with updated item")
    void updateRFQItem_returns200() {
        RFQItemUpdateRequest request = new RFQItemUpdateRequest(
                250, new BigDecimal("15.00"));
        RFQItemDTO updated = new RFQItemDTO();
        updated.setRfqItemId(7L);
        updated.setQty(250);
        when(rfqService.updateRFQItem(eq(7L), any(RFQItemUpdateRequest.class)))
                .thenReturn(updated);

        ResponseEntity<RFQItemDTO> response = controller.updateRFQItem(7L, request);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody().getQty()).isEqualTo(250);
    }

    @Test
    @DisplayName("DELETE /api/rfq/items/{itemId} → 204 no content")
    void deleteRFQItem_returns204() {
        ResponseEntity<Void> response = controller.deleteRFQItem(7L);

        assertThat(response.getStatusCode().value()).isEqualTo(204);
        assertThat(response.getBody()).isNull();
        verify(rfqService).deleteRFQItem(7L);
    }

    // ------------------------------------------------------- CONVERT TO PO

    @Test
    @DisplayName("POST /api/rfq/{id}/convert-to-po → 201 with PO DTO")
    void convertRFQToPO_returns201() {
        PODTO po = new PODTO(100L, 42L, LocalDate.now(), 5L, "Acme");
        when(rfqService.convertRFQToPO(42L)).thenReturn(po);

        ResponseEntity<PODTO> response = controller.convertRFQToPO(42L);

        assertThat(response.getStatusCode().value()).isEqualTo(201);
        assertThat(response.getBody().getPoId()).isEqualTo(100L);
    }

    // --------------------------------------------------- RECOMMEND SUPPLIERS

    @Test
    @DisplayName("POST /api/rfq/{id}/recommend-suppliers with body → 200 with AI recommendation")
    void recommendSuppliers_withBody_returns200() {
        RFQRecommendationRequestDTO request = new RFQRecommendationRequestDTO();
        request.setObjective("cost");
        SupplierRecommendationResponseDTO payload = new SupplierRecommendationResponseDTO();
        payload.setStatus("ok");
        when(rfqService.recommendSuppliersForRFQ(eq(42L), any(RFQRecommendationRequestDTO.class)))
                .thenReturn(payload);

        ResponseEntity<SupplierRecommendationResponseDTO> response =
                controller.recommendSuppliers(42L, request);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody()).isSameAs(payload);
    }

    @Test
    @DisplayName("POST /api/rfq/{id}/recommend-suppliers with NULL body → uses empty request object")
    void recommendSuppliers_withNullBody_substitutesEmptyRequest() {
        SupplierRecommendationResponseDTO payload = new SupplierRecommendationResponseDTO();
        payload.setStatus("ok");
        when(rfqService.recommendSuppliersForRFQ(eq(42L), any(RFQRecommendationRequestDTO.class)))
                .thenReturn(payload);

        controller.recommendSuppliers(42L, null);

        ArgumentCaptor<RFQRecommendationRequestDTO> captor =
                ArgumentCaptor.forClass(RFQRecommendationRequestDTO.class);
        verify(rfqService).recommendSuppliersForRFQ(eq(42L), captor.capture());
        // Controller must substitute a non-null empty object, NEVER forward null downstream.
        assertThat(captor.getValue()).isNotNull();
        assertThat(captor.getValue().getObjective()).isNull();
    }
}
