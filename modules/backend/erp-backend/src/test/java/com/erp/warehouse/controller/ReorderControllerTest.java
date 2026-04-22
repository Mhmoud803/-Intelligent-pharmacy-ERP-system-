package com.erp.warehouse.controller;

import com.erp.warehouse.dto.ReorderCheckResponse;
import com.erp.warehouse.service.ReorderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("ReorderController — pure unit test")
class ReorderControllerTest {

    @Mock private ReorderService reorderService;
    private ReorderController controller;

    @BeforeEach
    void setUp() {
        controller = new ReorderController(reorderService);
    }

    @Test
    @DisplayName("GET /api/warehouse/reorder/check/{productId} — below threshold → needsReorder=true")
    void checkReorder_whenBelowThreshold_returnsNeedsReorderTrue() {
        when(reorderService.checkReorderNeeded(10, 1L)).thenReturn(true);
        when(reorderService.getThreshold(10)).thenReturn(50);

        ResponseEntity<ReorderCheckResponse> response = controller.checkReorder(10, 1L);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        ReorderCheckResponse body = response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.productId()).isEqualTo(10);
        assertThat(body.warehouseId()).isEqualTo(1L);
        assertThat(body.needsReorder()).isTrue();
        assertThat(body.currentThreshold()).isEqualTo(50);
    }

    @Test
    @DisplayName("GET /api/warehouse/reorder/check/{productId} — above threshold → needsReorder=false")
    void checkReorder_whenAboveThreshold_returnsFalse() {
        when(reorderService.checkReorderNeeded(10, 1L)).thenReturn(false);
        when(reorderService.getThreshold(10)).thenReturn(50);

        ResponseEntity<ReorderCheckResponse> response = controller.checkReorder(10, 1L);

        assertThat(response.getBody().needsReorder()).isFalse();
        verify(reorderService).checkReorderNeeded(10, 1L);
        verify(reorderService).getThreshold(10);
    }
}
