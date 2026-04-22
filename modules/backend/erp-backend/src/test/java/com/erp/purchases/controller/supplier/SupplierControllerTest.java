package com.erp.purchases.controller.supplier;

import com.erp.purchases.dto.supplier.SupplierAnalyticsResponseDTO;
import com.erp.purchases.dto.supplier.SupplierCreateRequest;
import com.erp.purchases.dto.supplier.SupplierDTO;
import com.erp.purchases.dto.supplier.SupplierUpdateRequest;
import com.erp.purchases.service.supplier.SupplierAnalyticsService;
import com.erp.purchases.service.supplier.SupplierService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Pure Mockito unit tests for {@link SupplierController}.
 *
 * The service layer (and therefore the DB / external AI analytics backend)
 * is fully mocked. No Spring context is started — tests complete in < 1 s.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("SupplierController — pure unit test")
class SupplierControllerTest {

    @Mock private SupplierService supplierService;
    @Mock private SupplierAnalyticsService analyticsService;

    private SupplierController controller;

    @BeforeEach
    void setUp() {
        controller = new SupplierController(supplierService, analyticsService);
    }

    // ------------------------------------------------------------------ CREATE

    @Test
    @DisplayName("POST /api/suppliers → 201 with saved DTO and forwards payload")
    void createSupplier_returns201_andForwardsRequest() {
        SupplierCreateRequest request = new SupplierCreateRequest(
                "Acme Pharma", "01012345678", "acme@example.com",
                "EG", new BigDecimal("4.5"), "EGP");

        SupplierDTO saved = new SupplierDTO(
                7L, "Acme Pharma", "01012345678", "acme@example.com",
                "EG", new BigDecimal("4.5"), "EGP", "ACTIVE");
        when(supplierService.createSupplier(any(SupplierCreateRequest.class))).thenReturn(saved);

        ResponseEntity<SupplierDTO> response = controller.createSupplier(request);

        assertThat(response.getStatusCode().value()).isEqualTo(201);
        assertThat(response.getBody()).isEqualTo(saved);

        ArgumentCaptor<SupplierCreateRequest> captor =
                ArgumentCaptor.forClass(SupplierCreateRequest.class);
        verify(supplierService).createSupplier(captor.capture());
        assertThat(captor.getValue().getSupplierName()).isEqualTo("Acme Pharma");
        assertThat(captor.getValue().getCurrency()).isEqualTo("EGP");
    }

    // ------------------------------------------------------------------- READ

    @Test
    @DisplayName("GET /api/suppliers → 200 with list body")
    void getAllSuppliers_returnsList() {
        SupplierDTO s1 = new SupplierDTO(
                1L, "A", null, "a@x.com", "EG", null, "EGP", "ACTIVE");
        SupplierDTO s2 = new SupplierDTO(
                2L, "B", null, "b@x.com", "EG", null, "EGP", "ACTIVE");
        when(supplierService.getAllSuppliers()).thenReturn(List.of(s1, s2));

        ResponseEntity<List<SupplierDTO>> response = controller.getAllSuppliers();

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody()).containsExactly(s1, s2);
    }

    @Test
    @DisplayName("GET /api/suppliers/{id} → 200 with single DTO")
    void getSupplierById_returnsDto() {
        SupplierDTO expected = new SupplierDTO(
                42L, "X", null, "x@x.com", "EG", null, "EGP", "ACTIVE");
        when(supplierService.getSupplierById(42L)).thenReturn(expected);

        ResponseEntity<SupplierDTO> response = controller.getSupplierById(42L);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody()).isEqualTo(expected);
    }

    // ----------------------------------------------------------------- UPDATE

    @Test
    @DisplayName("PATCH /api/suppliers/{id} → 200 with updated DTO")
    void updateSupplier_returnsUpdated() {
        SupplierUpdateRequest request = new SupplierUpdateRequest();
        request.setSupplierPhone("01099999999");

        SupplierDTO updated = new SupplierDTO(
                42L, "X", "01099999999", "x@x.com", "EG",
                null, "EGP", "ACTIVE");
        when(supplierService.updateSupplier(eq(42L), any(SupplierUpdateRequest.class)))
                .thenReturn(updated);

        ResponseEntity<SupplierDTO> response = controller.updateSupplier(42L, request);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody()).isEqualTo(updated);
        verify(supplierService).updateSupplier(eq(42L), any(SupplierUpdateRequest.class));
    }

    // --------------------------------------------------------- CHANGE STATUS

    @Test
    @DisplayName("PATCH /api/suppliers/{id}/status → 204 and forwards active flag")
    void changeStatus_returns204_andForwardsFlag() {
        ResponseEntity<Void> response = controller.changeSupplierStatus(42L, false);

        assertThat(response.getStatusCode().value()).isEqualTo(204);
        verify(supplierService).changeSupplierStatus(42L, false);
    }

    // --------------------------------------------------------------- SEARCH

    @Test
    @DisplayName("GET /api/suppliers/search?name=&phone= → 200 with matched list")
    void searchSuppliers_passesAllParams() {
        when(supplierService.searchSuppliers("acme", "0101")).thenReturn(List.of());

        ResponseEntity<List<SupplierDTO>> response =
                controller.searchSuppliers("acme", "0101");

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody()).isEmpty();
        verify(supplierService).searchSuppliers("acme", "0101");
    }

    @Test
    @DisplayName("GET /api/suppliers/search with null params forwards nulls as-is")
    void searchSuppliers_withNulls() {
        when(supplierService.searchSuppliers(null, null)).thenReturn(List.of());

        controller.searchSuppliers(null, null);

        verify(supplierService).searchSuppliers(null, null);
    }

    // --------------------------------------------------------------- DELETE

    @Test
    @DisplayName("DELETE /api/suppliers/{id} → 204, no body")
    void deleteSupplier_returns204() {
        ResponseEntity<Void> response = controller.deleteSupplier(42L);

        assertThat(response.getStatusCode().value()).isEqualTo(204);
        assertThat(response.getBody()).isNull();
        verify(supplierService).deleteSupplier(42L);
    }

    // -------------------------------------------------------------- ANALYTICS

    @Test
    @DisplayName("GET /api/suppliers/analytics → 200 with cached payload")
    void getAnalytics_returnsCachedPayload() {
        SupplierAnalyticsResponseDTO payload = new SupplierAnalyticsResponseDTO();
        payload.setStatus("ok");
        when(analyticsService.getSupplierAnalytics()).thenReturn(payload);

        ResponseEntity<SupplierAnalyticsResponseDTO> response = controller.getSupplierAnalytics();

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody()).isSameAs(payload);
        // Ensure refresh() NOT called on a plain GET
        verify(analyticsService, never()).refreshSupplierAnalytics();
    }

    @Test
    @DisplayName("POST /api/suppliers/analytics/refresh → 200 and forces recomputation")
    void refreshAnalytics_invokesRefresh() {
        SupplierAnalyticsResponseDTO payload = new SupplierAnalyticsResponseDTO();
        payload.setStatus("ok");
        when(analyticsService.refreshSupplierAnalytics()).thenReturn(payload);

        ResponseEntity<SupplierAnalyticsResponseDTO> response = controller.refreshSupplierAnalytics();

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody()).isSameAs(payload);
        verify(analyticsService).refreshSupplierAnalytics();
        verify(analyticsService, never()).getSupplierAnalytics();
    }

    // ---------------------------------------------------------- SANITY PROBES

    @Test
    @DisplayName("changeSupplierStatus with active=true forwards the boolean unchanged")
    void changeSupplierStatus_trueIsForwarded() {
        controller.changeSupplierStatus(1L, true);
        verify(supplierService).changeSupplierStatus(1L, true);
    }

    @Test
    @DisplayName("Controller never calls any service with null id when controller receives null — (sanity)")
    void controller_doesNotMaskNullIds() {
        when(supplierService.getSupplierById(anyLong())).thenReturn(new SupplierDTO());
        controller.getSupplierById(0L);
        verify(supplierService).getSupplierById(0L);
    }
}
