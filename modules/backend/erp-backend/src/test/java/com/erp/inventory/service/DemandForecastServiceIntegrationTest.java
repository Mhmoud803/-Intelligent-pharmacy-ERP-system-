package com.erp.inventory.service;

import com.erp.inventory.dto.forecast.ForecastRequestDTO;
import com.erp.inventory.dto.forecast.ForecastResponseDTO;
import com.erp.inventory.entity.Product;
import com.erp.inventory.exception.NotFoundException;
import com.erp.inventory.repository.ProductRepository;
import com.erp.inventory.repository.BatchRepository;
import com.erp.inventory.repository.LocationRepository;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.web.reactive.function.client.WebClient;

import java.io.IOException;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

class DemandForecastServiceIntegrationTest {

    private static MockWebServer mockWebServer;

    private ProductRepository productRepository;
    private BatchRepository batchRepository;
    private LocationRepository locationRepository;
    private LowStockService lowStockService;
    private DemandForecastService demandForecastService;

    private UUID productId = UUID.randomUUID();
    private UUID inventoryId = UUID.randomUUID();
    private UUID missingId = UUID.randomUUID();

    @BeforeAll
    static void setUpServer() throws IOException {
        mockWebServer = new MockWebServer();
        mockWebServer.start();
    }

    @AfterAll
    static void tearDownServer() throws IOException {
        mockWebServer.shutdown();
    }

    @BeforeEach
    void setUp() {
        productRepository = Mockito.mock(ProductRepository.class);
        batchRepository = Mockito.mock(BatchRepository.class);
        locationRepository = Mockito.mock(LocationRepository.class);
        lowStockService = Mockito.mock(LowStockService.class);
        demandForecastService = new DemandForecastService(
                WebClient.builder(),
                productRepository,
                batchRepository,
                locationRepository,
                lowStockService,
                mockWebServer.url("/").toString(),
                5
        );
    }

    @Test
    void forecast_usesSkuAndWarehouseStock() throws Exception {
        Product product = new Product();
        product.setId(productId);
        product.setSku("ERP-SKU-42");

        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(batchRepository.calculateTotalValidQuantity(inventoryId, productId)).thenReturn(9);

        mockWebServer.enqueue(new MockResponse()
                .setResponseCode(200)
                .addHeader("Content-Type", "application/json")
                .setBody("""
                        {
                          "product_code":"ERP-SKU-42",
                          "item_name":"Mapped Product",
                          "weeks_forecast":[],
                          "total_forecast":12.0,
                          "safety_stock":2.0,
                          "current_stock":9.0,
                          "recommended_order":5,
                          "history_weeks":10,
                          "avg_weekly_demand":3.0
                        }
                        """));

        ForecastResponseDTO response = demandForecastService
                .forecast(new ForecastRequestDTO(productId, inventoryId, 6, 1.5));

        assertEquals("ERP-SKU-42", response.productCode());

        RecordedRequest recorded = mockWebServer.takeRequest();
        String requestBody = recorded.getBody().readUtf8();
        assertTrue(requestBody.contains("\"product_code\":\"ERP-SKU-42\""));
        assertTrue(requestBody.contains("\"current_stock\":9.0"));
        assertTrue(requestBody.contains("\"weeks_ahead\":6"));
        assertTrue(requestBody.contains("\"safety_stock_weeks\":1.5"));
    }

    @Test
    void forecast_throwsWhenProductMissing() {
        when(productRepository.findById(missingId)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> demandForecastService.forecast(new ForecastRequestDTO(missingId, inventoryId, 4, 1.0)));
    }
}
