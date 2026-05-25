package com.erp.inventory.controller;

import com.erp.inventory.dto.forecast.ForecastHealthResponseDTO;
import com.erp.inventory.dto.forecast.ForecastProductDetailResponseDTO;
import com.erp.inventory.dto.forecast.ForecastProductListResponseDTO;
import com.erp.inventory.dto.forecast.ForecastRequestDTO;
import com.erp.inventory.dto.forecast.ForecastResponseDTO;
import com.erp.inventory.exception.ForecastServiceException;
import com.erp.inventory.service.DemandForecastService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/inventory/forecast")
@CrossOrigin(origins = "*")
public class DemandForecastController {

    private final DemandForecastService demandForecastService;

    public DemandForecastController(DemandForecastService demandForecastService) {
        this.demandForecastService = demandForecastService;
    }

    @GetMapping("/health")
    public ResponseEntity<?> health() {
        try {
            ForecastHealthResponseDTO response = demandForecastService.health();
            return ResponseEntity.ok(response);
        } catch (ForecastServiceException ex) {
            return upstreamError(ex);
        }
    }

    @GetMapping("/products")
    public ResponseEntity<?> listProducts() {
        try {
            ForecastProductListResponseDTO response = demandForecastService.listProducts();
            return ResponseEntity.ok(response);
        } catch (ForecastServiceException ex) {
            return upstreamError(ex);
        }
    }

    @GetMapping("/products/{productCode}")
    public ResponseEntity<?> getProductDetails(@PathVariable String productCode) {
        try {
            ForecastProductDetailResponseDTO response = demandForecastService.getProductDetails(productCode);
            return ResponseEntity.ok(response);
        } catch (ForecastServiceException ex) {
            return upstreamError(ex);
        }
    }

    @PostMapping
    public ResponseEntity<?> forecast(@Valid @RequestBody ForecastRequestDTO request) {
        try {
            ForecastResponseDTO response = demandForecastService.forecast(request);
            return ResponseEntity.ok(response);
        } catch (ForecastServiceException ex) {
            return upstreamError(ex);
        }
    }

    @PostMapping("/product/{productId}")
    public ResponseEntity<?> forecastByInventoryProduct(
            @PathVariable Integer productId,
            @RequestParam Long warehouseId,
            @RequestParam(defaultValue = "4") Integer weeksAhead,
            @RequestParam(defaultValue = "1.0") Double safetyStockWeeks
    ) {
        try {
            ForecastResponseDTO response = demandForecastService.forecastForInventoryProduct(
                    productId, warehouseId, weeksAhead, safetyStockWeeks
            );
            return ResponseEntity.ok(response);
        } catch (ForecastServiceException ex) {
            return upstreamError(ex);
        }
    }

    @PostMapping("/replenish")
    public ResponseEntity<?> createReplenishmentFromForecast(@Valid @RequestBody com.erp.inventory.dto.forecast.ForecastReplenishRequest request) {
        try {
            com.erp.inventory.dto.ReplenishmentRequestDto response = demandForecastService.createReplenishmentFromForecast(
                    request.productId(), request.suggestedQty(), request.locationId()
            );
            return ResponseEntity.ok(response);
        } catch (com.erp.inventory.exception.ConflictException | com.erp.inventory.exception.NotFoundException ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        } catch (ForecastServiceException ex) {
            return upstreamError(ex);
        }
    }

    private ResponseEntity<Map<String, Object>> upstreamError(ForecastServiceException ex) {
        return ResponseEntity
                .status(HttpStatusCode.valueOf(ex.getStatusCode()))
                .body(Map.of(
                        "message", ex.getMessage(),
                        "upstreamBody", ex.getResponseBody()
                ));
    }
}
