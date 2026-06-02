package com.erp.inventory.service;

import com.erp.inventory.dto.forecast.ForecastHealthResponseDTO;
import com.erp.inventory.dto.forecast.ForecastProductDetailResponseDTO;
import com.erp.inventory.dto.forecast.ForecastProductListResponseDTO;
import com.erp.inventory.dto.forecast.ForecastProductItemDTO;
import com.erp.inventory.dto.forecast.ForecastRequestDTO;
import com.erp.inventory.dto.forecast.ForecastResponseDTO;
import com.erp.inventory.entity.Product;
import com.erp.inventory.exception.ForecastServiceException;
import com.erp.inventory.exception.NotFoundException;
import com.erp.inventory.repository.ProductRepository;
import com.erp.inventory.repository.BatchRepository;
import com.erp.inventory.repository.LocationRepository;
import com.erp.inventory.entity.Location;
import com.erp.warehouse.service.WarehouseInventoryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.time.Duration;
import java.util.UUID;

@Service
public class DemandForecastService {

    private static final Logger log = LoggerFactory.getLogger(DemandForecastService.class);

    private final WebClient webClient;
    private final int timeoutSeconds;
    private final ProductRepository productRepository;
    private final BatchRepository batchRepository;
    private final LocationRepository locationRepository;
    private final LowStockService lowStockService;

    public DemandForecastService(
            WebClient.Builder webClientBuilder,
            ProductRepository productRepository,
            BatchRepository batchRepository,
            LocationRepository locationRepository,
            LowStockService lowStockService,
            @Value("${ai.demand-forecast.url:http://localhost:8000}") String forecastApiUrl,
            @Value("${ai.demand-forecast.timeout-seconds:120}") int timeoutSeconds
    ) {
        this.webClient = webClientBuilder
                .baseUrl(forecastApiUrl)
                .defaultHeader("Accept", MediaType.APPLICATION_JSON_VALUE)
                .build();
        this.timeoutSeconds = timeoutSeconds;
        this.productRepository = productRepository;
        this.batchRepository = batchRepository;
        this.locationRepository = locationRepository;
        this.lowStockService = lowStockService;
    }

    public ForecastHealthResponseDTO health() {
        return webClient.get()
                .uri("/health")
                .retrieve()
                .bodyToMono(ForecastHealthResponseDTO.class)
                .timeout(Duration.ofSeconds(timeoutSeconds))
                .onErrorMap(WebClientResponseException.class, this::mapUpstreamError)
                .onErrorMap(ex -> !(ex instanceof ForecastServiceException), ex ->
                        new RuntimeException("Cannot reach demand forecast service: " + ex.getMessage(), ex))
                .block();
    }

    public ForecastProductListResponseDTO listProducts() {
        return webClient.get()
                .uri("/api/v1/products")
                .retrieve()
                .bodyToMono(ForecastProductListResponseDTO.class)
                .timeout(Duration.ofSeconds(timeoutSeconds))
                .onErrorMap(WebClientResponseException.class, this::mapUpstreamError)
                .onErrorMap(ex -> !(ex instanceof ForecastServiceException), ex ->
                        new RuntimeException("Cannot reach demand forecast service: " + ex.getMessage(), ex))
                .block();
    }

    public ForecastProductDetailResponseDTO getProductDetails(String productCode) {
        return webClient.get()
                .uri("/api/v1/products/{productCode}", productCode)
                .retrieve()
                .bodyToMono(ForecastProductDetailResponseDTO.class)
                .timeout(Duration.ofSeconds(timeoutSeconds))
                .onErrorMap(WebClientResponseException.class, this::mapUpstreamError)
                .onErrorMap(ex -> !(ex instanceof ForecastServiceException), ex ->
                        new RuntimeException("Cannot reach demand forecast service: " + ex.getMessage(), ex))
                .block();
    }

    private record AIForecastPayload(
            @JsonProperty("product_code") String productCode,
            @JsonProperty("weeks_ahead") Integer weeksAhead,
            @JsonProperty("current_stock") Double currentStock,
            @JsonProperty("safety_stock_weeks") Double safetyStockWeeks
    ) {}

    public ForecastResponseDTO forecast(ForecastRequestDTO request) {
        Product product = productRepository.findById(request.productId())
                .orElseThrow(() -> new NotFoundException("Product not found: " + request.productId()));

        ForecastProductListResponseDTO aiProducts = listProducts();
        String productCode = aiProducts.products().stream()
                .filter(p -> p.itemName() != null && p.itemName().equalsIgnoreCase(product.getName()))
                .map(ForecastProductItemDTO::productCode)
                .findFirst()
                .orElse(product.getSku());

        if (productCode == null || productCode.isBlank()) {
            throw new IllegalStateException("Product " + request.productId() + " has no SKU mapped to forecast product code.");
        }

        Integer currentStock = 0;
        try {
            currentStock = batchRepository.calculateTotalValidQuantity(request.inventoryId(), request.productId());
            if (currentStock == null) {
                currentStock = 0;
            }
        } catch (Exception e) {
            log.error("Failed to calculate batch stock for product {} at location {}: {}", 
                    request.productId(), request.inventoryId(), e.getMessage(), e);
            currentStock = 0;
        }

        AIForecastPayload payload = new AIForecastPayload(
                productCode,
                request.weeksAhead() != null ? request.weeksAhead() : 4,
                currentStock.doubleValue(),
                request.safetyStockWeeks() != null ? request.safetyStockWeeks() : 1.0
        );

        try {
            return webClient.post()
                    .uri("/api/v1/forecast")
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(payload)
                    .retrieve()
                    .bodyToMono(ForecastResponseDTO.class)
                    .timeout(Duration.ofSeconds(timeoutSeconds))
                    .onErrorMap(WebClientResponseException.class, this::mapUpstreamError)
                    .onErrorMap(ex -> !(ex instanceof ForecastServiceException), ex ->
                            new RuntimeException("Cannot reach demand forecast service: " + ex.getMessage(), ex))
                    .block();
        } catch (Exception e) {
            log.error("Demand forecasting prediction failed for product {}: {}", request.productId(), e.getMessage(), e);
            throw e;
        }
    }

    public com.erp.inventory.dto.ReplenishmentRequestDto createReplenishmentFromForecast(UUID productId, Integer suggestedQty, UUID locationId) {
        Location location = locationRepository.findById(locationId)
                .orElseThrow(() -> new NotFoundException("Location not found"));

        UUID targetLocationId = (location.getParentLocation() != null)
                ? location.getParentLocation().getId()
                : UUID.fromString("11111111-1111-1111-1111-111111111111");

        com.erp.inventory.dto.CreateReplenishmentRequest request = new com.erp.inventory.dto.CreateReplenishmentRequest(
            productId,
            suggestedQty,
            locationId,
            targetLocationId,
            "AI Forecast Suggestion"
        );
        return lowStockService.createReplenishmentRequest(request);
    }

    private ForecastServiceException mapUpstreamError(WebClientResponseException ex) {
        String responseBody = ex.getResponseBodyAsString();
        String message = "Demand forecast service returned HTTP "
                + ex.getStatusCode().value() + ": " + responseBody;
        return new ForecastServiceException(ex.getStatusCode().value(), message, responseBody, ex);
    }
}
