package com.erp.inventory.service;

import com.erp.inventory.dto.forecast.ForecastRequestDTO;
import com.erp.inventory.dto.forecast.ForecastResponseDTO;
import com.erp.inventory.entity.Product;
import com.erp.inventory.exception.NotFoundException;
import com.erp.inventory.repository.ProductRepository;
import com.erp.warehouse.service.WarehouseInventoryService;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

class DemandForecastServiceIntegrationTest {

    private static MockWebServer mockWebServer;

    private ProductRepository productRepository;
    private WarehouseInventoryService warehouseInventoryService;
    private LowStockService lowStockService;
    private DemandForecastService demandForecastService;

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
        warehouseInventoryService = Mockito.mock(WarehouseInventoryService.class);
        lowStockService = Mockito.mock(LowStockService.class);
        demandForecastService = new DemandForecastService(
                WebClient.builder(),
                productRepository,
                warehouseInventoryService,
                lowStockService,
                mockWebServer.url("/").toString(),
                5
        );
    }

    @Test
    void forecast_postsExpectedPayloadAndParsesResponse() throws Exception {
        mockWebServer.enqueue(new MockResponse()
                .setResponseCode(200)
                .addHeader("Content-Type", "application/json")
                .setBody("""
                        {
                          "product_code":"SKU-123",
                          "item_name":"Item Name",
                          "weeks_forecast":[{"week":1,"forecast":10.0,"lower_80":8.0,"upper_80":12.0,"lower_95":6.0,"upper_95":14.0}],
                          "total_forecast":10.0,
                          "safety_stock":2.0,
                          "current_stock":5.0,
                          "recommended_order":7,
                          "history_weeks":26,
                          "avg_weekly_demand":9.5
                        }
                        """));

        ForecastResponseDTO response = demandForecastService.forecast(
                new ForecastRequestDTO("SKU-123", 4, 5.0, 1.0)
        );

        assertEquals("SKU-123", response.productCode());
        assertEquals(7, response.recommendedOrder());

        RecordedRequest recorded = mockWebServer.takeRequest();
        assertEquals("/api/v1/forecast", recorded.getPath());
        assertEquals("POST", recorded.getMethod());
        String requestBody = recorded.getBody().readUtf8();
        assertTrue(requestBody.contains("\"product_code\":\"SKU-123\""));
        assertTrue(requestBody.contains("\"current_stock\":5.0"));
    }

    @Test
    void forecastForInventoryProduct_usesSkuAndWarehouseStock() throws Exception {
        Product product = new Product();
        product.setId(42);
        product.setSku("ERP-SKU-42");

        when(productRepository.findById(42)).thenReturn(Optional.of(product));
        when(warehouseInventoryService.getAvailableStock(42, 3L)).thenReturn(9);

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
                .forecastForInventoryProduct(42, 3L, 6, 1.5);

        assertEquals("ERP-SKU-42", response.productCode());

        RecordedRequest recorded = mockWebServer.takeRequest();
        String requestBody = recorded.getBody().readUtf8();
        assertTrue(requestBody.contains("\"product_code\":\"ERP-SKU-42\""));
        assertTrue(requestBody.contains("\"current_stock\":9.0"));
        assertTrue(requestBody.contains("\"weeks_ahead\":6"));
        assertTrue(requestBody.contains("\"safety_stock_weeks\":1.5"));
    }

    @Test
    void forecastForInventoryProduct_throwsWhenProductMissing() {
        when(productRepository.findById(999)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> demandForecastService.forecastForInventoryProduct(999, 1L, 4, 1.0));
    }
}
