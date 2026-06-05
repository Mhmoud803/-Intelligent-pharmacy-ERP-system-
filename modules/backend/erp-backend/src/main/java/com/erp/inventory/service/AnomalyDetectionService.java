package com.erp.inventory.service;

import com.erp.inventory.dto.anomaly.AnomalyProductDetailResponseDTO;
import com.erp.inventory.dto.anomaly.AnomalyProductListResponseDTO;
import com.erp.inventory.dto.anomaly.AnomalySummaryResponseDTO;
import com.erp.inventory.exception.ForecastServiceException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.time.Duration;
import java.time.Instant;

@Service
public class AnomalyDetectionService {

    private static final Logger log = LoggerFactory.getLogger(AnomalyDetectionService.class);

    private final WebClient webClient;
    private final int timeoutSeconds;
    
    // Caching fields to protect Python service from high traffic
    private AnomalySummaryResponseDTO cachedSummary;
    private Instant summaryCacheTime;
    
    private AnomalyProductListResponseDTO cachedProducts;
    private Instant productsCacheTime;
    
    private static final Duration CACHE_TTL = Duration.ofMinutes(15);

    public AnomalyDetectionService(
            WebClient.Builder webClientBuilder,
            @Value("${ai.demand-forecast.url:http://localhost:8000}") String forecastApiUrl,
            @Value("${ai.demand-forecast.timeout-seconds:120}") int timeoutSeconds
    ) {
        this.webClient = webClientBuilder
                .baseUrl(forecastApiUrl)
                .defaultHeader("Accept", MediaType.APPLICATION_JSON_VALUE)
                .codecs(configurer -> configurer.defaultCodecs().maxInMemorySize(16 * 1024 * 1024))
                .build();
        this.timeoutSeconds = timeoutSeconds;
    }

    public synchronized AnomalySummaryResponseDTO getSummary() {
        if (cachedSummary != null && summaryCacheTime != null && 
                Instant.now().isBefore(summaryCacheTime.plus(CACHE_TTL))) {
            return cachedSummary;
        }
        
        try {
            log.info("Fetching fresh anomaly summary from AI service...");
            AnomalySummaryResponseDTO summary = webClient.get()
                    .uri("/api/v1/anomaly/summary")
                    .retrieve()
                    .bodyToMono(AnomalySummaryResponseDTO.class)
                    .timeout(Duration.ofSeconds(timeoutSeconds))
                    .onErrorMap(WebClientResponseException.class, this::mapUpstreamError)
                    .onErrorMap(ex -> !(ex instanceof ForecastServiceException), ex ->
                            new RuntimeException("Cannot reach anomaly service: " + ex.getMessage(), ex))
                    .block();
            
            cachedSummary = summary;
            summaryCacheTime = Instant.now();
            return summary;
        } catch (Exception e) {
            log.error("Failed to fetch anomaly summary: {}", e.getMessage(), e);
            if (cachedSummary != null) {
                log.warn("Returning stale cached anomaly summary as fallback.");
                return cachedSummary;
            }
            throw e;
        }
    }

    public synchronized AnomalyProductListResponseDTO getProducts() {
        if (cachedProducts != null && productsCacheTime != null && 
                Instant.now().isBefore(productsCacheTime.plus(CACHE_TTL))) {
            return cachedProducts;
        }
        
        try {
            log.info("Fetching fresh anomaly products list from AI service...");
            AnomalyProductListResponseDTO products = webClient.get()
                    .uri("/api/v1/anomaly/products")
                    .retrieve()
                    .bodyToMono(AnomalyProductListResponseDTO.class)
                    .timeout(Duration.ofSeconds(timeoutSeconds))
                    .onErrorMap(WebClientResponseException.class, this::mapUpstreamError)
                    .onErrorMap(ex -> !(ex instanceof ForecastServiceException), ex ->
                            new RuntimeException("Cannot reach anomaly service: " + ex.getMessage(), ex))
                    .block();
            
            cachedProducts = products;
            productsCacheTime = Instant.now();
            return products;
        } catch (Exception e) {
            log.error("Failed to fetch anomaly products: {}", e.getMessage(), e);
            if (cachedProducts != null) {
                log.warn("Returning stale cached anomaly products list as fallback.");
                return cachedProducts;
            }
            throw e;
        }
    }

    public AnomalyProductDetailResponseDTO getProductDetails(String productCode) {
        log.info("Fetching anomaly product details for {} from AI service...", productCode);
        return webClient.get()
                .uri("/api/v1/anomaly/products/{productCode}", productCode)
                .retrieve()
                .bodyToMono(AnomalyProductDetailResponseDTO.class)
                .timeout(Duration.ofSeconds(timeoutSeconds))
                .onErrorMap(WebClientResponseException.class, this::mapUpstreamError)
                .onErrorMap(ex -> !(ex instanceof ForecastServiceException), ex ->
                        new RuntimeException("Cannot reach anomaly service: " + ex.getMessage(), ex))
                .block();
    }

    private ForecastServiceException mapUpstreamError(WebClientResponseException ex) {
        String responseBody = ex.getResponseBodyAsString();
        String message = "Anomaly service returned HTTP "
                + ex.getStatusCode().value() + ": " + responseBody;
        return new ForecastServiceException(ex.getStatusCode().value(), message, responseBody, ex);
    }
}
