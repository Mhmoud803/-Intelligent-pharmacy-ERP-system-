package com.erp.inventory.controller;

import com.erp.inventory.dto.forecast.ForecastHealthResponseDTO;
import com.erp.inventory.dto.forecast.ForecastRequestDTO;
import com.erp.inventory.dto.forecast.ForecastResponseDTO;
import com.erp.inventory.exception.ForecastServiceException;
import com.erp.inventory.service.DemandForecastService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DemandForecastControllerTest {

    @Mock
    private DemandForecastService demandForecastService;

    private DemandForecastController controller;

    @BeforeEach
    void setUp() {
        controller = new DemandForecastController(demandForecastService);
    }

    @Test
    void health_returns200WhenServiceResponds() {
        when(demandForecastService.health())
                .thenReturn(new ForecastHealthResponseDTO("ok", "amazon/chronos-2", 100, 20));

        ResponseEntity<?> response = controller.health();

        assertEquals(200, response.getStatusCode().value());
        assertInstanceOf(ForecastHealthResponseDTO.class, response.getBody());
    }

    @Test
    void forecast_returnsUpstreamStatusAndBody_whenServiceThrowsForecastServiceException() {
        ForecastServiceException exception = new ForecastServiceException(
                422,
                "Demand forecast service returned HTTP 422",
                "{\"detail\":\"insufficient history\"}",
                null
        );
        when(demandForecastService.forecast(any(ForecastRequestDTO.class))).thenThrow(exception);

        ForecastRequestDTO request = new ForecastRequestDTO("SKU-1", 4, 10.0, 1.0);
        ResponseEntity<?> response = controller.forecast(request);

        assertEquals(422, response.getStatusCode().value());
        assertInstanceOf(Map.class, response.getBody());
        Map<?, ?> body = (Map<?, ?>) response.getBody();
        assertEquals("{\"detail\":\"insufficient history\"}", body.get("upstreamBody"));
    }

    @Test
    void forecastByInventoryProduct_returns200WhenServiceResponds() {
        ForecastResponseDTO payload = new ForecastResponseDTO(
                "SKU-2",
                "Test Item",
                List.of(),
                15.0,
                4.0,
                5.0,
                14.0,
                20,
                8.5
        );
        when(demandForecastService.forecastForInventoryProduct(10, 2L, 4, 1.0))
                .thenReturn(payload);

        ResponseEntity<?> response = controller.forecastByInventoryProduct(10, 2L, 4, 1.0);

        assertEquals(200, response.getStatusCode().value());
        assertEquals(payload, response.getBody());
    }
}
