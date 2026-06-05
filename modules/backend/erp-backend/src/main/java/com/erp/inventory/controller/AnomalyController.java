package com.erp.inventory.controller;

import com.erp.inventory.dto.anomaly.AnomalyProductDetailResponseDTO;
import com.erp.inventory.dto.anomaly.AnomalyProductListResponseDTO;
import com.erp.inventory.dto.anomaly.AnomalySummaryResponseDTO;
import com.erp.inventory.exception.ForecastServiceException;
import com.erp.inventory.service.AnomalyDetectionService;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/purchases/anomaly")
@CrossOrigin(origins = "*")
public class AnomalyController {

    private final AnomalyDetectionService anomalyDetectionService;

    public AnomalyController(AnomalyDetectionService anomalyDetectionService) {
        this.anomalyDetectionService = anomalyDetectionService;
    }

    @GetMapping("/summary")
    public ResponseEntity<?> getSummary() {
        try {
            AnomalySummaryResponseDTO summary = anomalyDetectionService.getSummary();
            return ResponseEntity.ok(summary);
        } catch (ForecastServiceException ex) {
            return upstreamError(ex);
        }
    }

    @GetMapping("/products")
    public ResponseEntity<?> getProducts() {
        try {
            AnomalyProductListResponseDTO products = anomalyDetectionService.getProducts();
            return ResponseEntity.ok(products);
        } catch (ForecastServiceException ex) {
            return upstreamError(ex);
        }
    }

    @GetMapping("/products/{productCode}")
    public ResponseEntity<?> getProductDetails(@PathVariable String productCode) {
        try {
            AnomalyProductDetailResponseDTO details = anomalyDetectionService.getProductDetails(productCode);
            return ResponseEntity.ok(details);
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
