package com.erp.purchases.service.supplier;

import com.erp.purchases.dto.supplier.SupplierAnalyticsResponseDTO;
import com.erp.purchases.dto.supplier.SupplierRecommendationRequestDTO;
import com.erp.purchases.dto.supplier.SupplierRecommendationResponseDTO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;

import java.time.Duration;

/**
 * Communicates with the Python AI analytics micro-service (Flask, port 5001)
 * using Spring WebFlux WebClient.
 *
 * Configuration (application.yml):
 *   ai.supplier-analytics.url: http://localhost:5001
 *   ai.supplier-analytics.timeout-seconds: 60
 */
@Service
public class SupplierAnalyticsService {

    private final WebClient webClient;
    private final int timeoutSeconds;

    public SupplierAnalyticsService(
            WebClient.Builder webClientBuilder,
            @Value("${ai.supplier-analytics.url:http://localhost:5001}") String aiUrl,
            @Value("${ai.supplier-analytics.timeout-seconds:60}") int timeoutSeconds) {

        this.webClient      = webClientBuilder
                .baseUrl(aiUrl)
                .defaultHeader("Accept", MediaType.APPLICATION_JSON_VALUE)
                .build();
        this.timeoutSeconds = timeoutSeconds;
    }

    /**
     * Fetch the ranked supplier analytics from the AI service.
     * Blocks for up to {@code timeoutSeconds} seconds.
     *
     * @return response DTO with rankings, KPIs and summary
     * @throws RuntimeException wrapping WebClient errors
     */
    public SupplierAnalyticsResponseDTO getSupplierAnalytics() {
        return webClient.get()
                .uri("/api/analytics/suppliers")
                .retrieve()
                .bodyToMono(SupplierAnalyticsResponseDTO.class)
                .timeout(Duration.ofSeconds(timeoutSeconds))
                .onErrorMap(WebClientResponseException.class, ex ->
                        new RuntimeException("AI service returned HTTP " + ex.getStatusCode()
                                + ": " + ex.getResponseBodyAsString(), ex))
                .onErrorMap(Exception.class, ex ->
                        new RuntimeException("Cannot reach AI analytics service: " + ex.getMessage(), ex))
                .block();
    }

    /**
     * Trigger a cache refresh on the AI service and return updated results.
     */
    public SupplierAnalyticsResponseDTO refreshSupplierAnalytics() {
        return webClient.post()
                .uri("/api/analytics/suppliers/refresh")
                .retrieve()
                .bodyToMono(SupplierAnalyticsResponseDTO.class)
                .timeout(Duration.ofSeconds(timeoutSeconds))
                .onErrorResume(ex -> {
                    // If refresh fails (e.g. service busy), fall back to cached GET
                    return Mono.error(new RuntimeException(
                            "AI service refresh failed: " + ex.getMessage(), ex));
                })
                .block();
    }

            public SupplierRecommendationResponseDTO recommendSuppliers(SupplierRecommendationRequestDTO request) {
            return webClient.post()
                .uri("/api/recommendations/suppliers")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .retrieve()
                .bodyToMono(SupplierRecommendationResponseDTO.class)
                .timeout(Duration.ofSeconds(timeoutSeconds))
                .onErrorMap(WebClientResponseException.class, ex ->
                    new RuntimeException("AI recommendation service returned HTTP " + ex.getStatusCode()
                        + ": " + ex.getResponseBodyAsString(), ex))
                .onErrorMap(Exception.class, ex ->
                    new RuntimeException("Cannot reach AI recommendation service: " + ex.getMessage(), ex))
                .block();
            }

    /**
     * Lightweight health probe — returns true if the Python service is reachable.
     */
    public boolean isAiServiceHealthy() {
        try {
            String body = webClient.get()
                    .uri("/health")
                    .retrieve()
                    .bodyToMono(String.class)
                    .timeout(Duration.ofSeconds(5))
                    .block();
            return body != null && body.contains("ok");
        } catch (Exception e) {
            return false;
        }
    }
}
