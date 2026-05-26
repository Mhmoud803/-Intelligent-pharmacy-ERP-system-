package com.erp.purchases.service.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Data;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.netty.http.client.HttpClient;

import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * Client Service for querying the Python FastAPI Lead Time Prediction ML Model.
 */
@Service
public class LeadTimePredictionService {

    private static final Logger logger = LoggerFactory.getLogger(LeadTimePredictionService.class);
    private static final int TIMEOUT_SECONDS = 5; // Low latency expected for regression models
    private static final double DEFAULT_LEAD_TIME_DAYS = 4.0;

    private final WebClient webClient;
    private final String aiServiceUrl;

    public LeadTimePredictionService(
            @Value("${ai.supplier-analytics.url:http://localhost:8000}") String aiServiceUrl) {
        this.aiServiceUrl = aiServiceUrl;

        // Configure WebClient with 5s timeout
        HttpClient httpClient = HttpClient.create()
                .responseTimeout(Duration.ofSeconds(TIMEOUT_SECONDS));

        this.webClient = WebClient.builder()
                .baseUrl(aiServiceUrl)
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .build();

        logger.info("LeadTimePredictionService initialized with Python AI base URL: {}, timeout: {}s",
                aiServiceUrl, TIMEOUT_SECONDS);
    }

    /**
     * Sends a POST request to FastAPI to predict the lead time of a candidate supplier
     * for a specific product, quantity, and date.
     *
     * @param supplierId The database ID of the supplier.
     * @param productId  The database ID of the product.
     * @param quantity   The quantity to be ordered.
     * @param orderDate  The order placement date.
     * @return predicted lead time in decimal days, or 4.0 fallback if unavailable.
     */
    public double predictLeadTime(Long supplierId, Integer productId, int quantity, LocalDate orderDate) {
        if (supplierId == null || productId == null || orderDate == null) {
            logger.warn("Prediction input contains nulls. Falling back to default lead time of {} days.", DEFAULT_LEAD_TIME_DAYS);
            return DEFAULT_LEAD_TIME_DAYS;
        }

        // Format date to ISO String e.g. "2026-05-25"
        String orderDateStr = orderDate.format(DateTimeFormatter.ISO_LOCAL_DATE);

        PredictRequest requestBody = new PredictRequest();
        requestBody.setSupplierId(String.valueOf(supplierId));
        requestBody.setProductId(String.valueOf(productId));
        requestBody.setQuantity(quantity);
        requestBody.setOrderDate(orderDateStr);

        logger.debug("Querying AI Lead Time for Supplier: {}, Product: {}, Qty: {}, Date: {}",
                supplierId, productId, quantity, orderDateStr);

        try {
            PredictResponse response = this.webClient.post()
                    .uri("/api/analytics/suppliers/predict-lead-time")
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(PredictResponse.class)
                    .timeout(Duration.ofSeconds(TIMEOUT_SECONDS))
                    .onErrorResume(e -> {
                        logger.error("Error communicating with AI Lead Time service: {}. Falling back to default.", e.getMessage());
                        return Mono.empty();
                    })
                    .block();

            if (response != null && "success".equals(response.getStatus())) {
                logger.debug("AI Lead Time response received: {} days (isColdStart: {})",
                        response.getPredictedLeadTimeDays(), response.isColdStart());
                return response.getPredictedLeadTimeDays();
            }

        } catch (Exception e) {
            logger.error("Exception during lead time prediction: {}. Falling back to default.", e.getMessage());
        }

        return DEFAULT_LEAD_TIME_DAYS;
    }

    // Inner DTO Request Class
    @Data
    public static class PredictRequest {
        private String supplierId;
        private String productId;
        private int quantity;
        private String orderDate;
    }

    // Inner DTO Response Class
    @Data
    public static class PredictResponse {
        private String status;
        private String supplierId;
        private String productId;
        private double predictedLeadTimeDays;
        private boolean isColdStart;
    }
}
