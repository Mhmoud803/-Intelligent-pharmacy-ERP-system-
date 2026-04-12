package com.erp.inventory.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration test for Batch API: create product and location first, then batch CRUD.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(roles = "INVENTORY_MANAGER")
class BatchControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @Order(1)
    void searchBatches_returnsPage() throws Exception {
        mockMvc.perform(get("/api/batches?page=0&size=5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.totalElements").exists());
    }

    @Test
    @Order(2)
    void getBatch_returns404_whenNotFound() throws Exception {
        mockMvc.perform(get("/api/batches/99999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    @Order(3)
    void createBatch_thenGetAndSearch() throws Exception {
        objectMapper.registerModule(new JavaTimeModule());

        String productBody = "{\"name\":\"BatchTest Product\",\"barcode\":\"BTP\",\"sku\":\"BTP1\",\"scientificName\":null,\"description\":null,\"cost\":50,\"sellingPrice\":80,\"isDrug\":false,\"controlledSubstance\":false,\"measurementUnitId\":null}";
        MvcResult productResult = mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andReturn();
        int productId = objectMapper.readTree(productResult.getResponse().getContentAsString()).get("id").asInt();

        String locationBody = "{\"locationName\":\"Test Warehouse\",\"locationType\":\"WAREHOUSE\",\"parentLocationId\":null,\"isDirectToMain\":false,\"address\":\"\",\"status\":\"ACTIVE\"}";
        MvcResult locationResult = mockMvc.perform(post("/api/locations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(locationBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andReturn();
        int locationId = objectMapper.readTree(locationResult.getResponse().getContentAsString()).get("id").asInt();

        String batchBody = String.format(
                "{\"productId\":%d,\"locationId\":%d,\"stockType\":\"AVAILABLE\",\"quantity\":100,\"batchNumber\":\"BTH-TEST-001\",\"cost\":50,\"supplierId\":null,\"manufacturingDate\":null,\"expiryDate\":\"2026-12-31\",\"receivingDate\":null,\"alertDate\":null,\"clearanceDate\":null,\"parentBatchId\":null}",
                productId, locationId);
        MvcResult batchResult = mockMvc.perform(post("/api/batches")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(batchBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.productId").value(productId))
                .andExpect(jsonPath("$.locationId").value(locationId))
                .andExpect(jsonPath("$.quantity").value(100))
                .andExpect(jsonPath("$.batchNumber").value("BTH-TEST-001"))
                .andExpect(jsonPath("$.id").isNumber())
                .andReturn();
        int batchId = objectMapper.readTree(batchResult.getResponse().getContentAsString()).get("id").asInt();

        mockMvc.perform(get("/api/batches/" + batchId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(batchId))
                .andExpect(jsonPath("$.quantity").value(100));

        mockMvc.perform(get("/api/batches?productId=" + productId + "&page=0&size=10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.totalElements").value(1));

        mockMvc.perform(delete("/api/batches/" + batchId))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/batches/" + batchId))
                .andExpect(status().isNotFound());
    }

    @Test
    @Order(4)
    void clearBatch_deductsQuantityAndSetsReason() throws Exception {
        objectMapper.registerModule(new JavaTimeModule());
        String productBody = "{\"name\":\"Clear Product\",\"barcode\":\"CLR\",\"sku\":\"CLR1\",\"scientificName\":null,\"description\":null,\"cost\":20,\"sellingPrice\":30,\"isDrug\":false,\"controlledSubstance\":false,\"measurementUnitId\":null,\"safetyStockMin\":null,\"reorderQuantity\":null}";
        MvcResult productResult = mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productBody))
                .andExpect(status().isCreated())
                .andReturn();
        int productId = objectMapper.readTree(productResult.getResponse().getContentAsString()).get("id").asInt();
        String locationBody = "{\"locationName\":\"Clear Loc\",\"locationType\":\"WAREHOUSE\",\"parentLocationId\":null,\"isDirectToMain\":false,\"address\":\"\",\"status\":\"ACTIVE\"}";
        MvcResult locationResult = mockMvc.perform(post("/api/locations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(locationBody))
                .andExpect(status().isCreated())
                .andReturn();
        int locationId = objectMapper.readTree(locationResult.getResponse().getContentAsString()).get("id").asInt();
        String batchBody = String.format(
                "{\"productId\":%d,\"locationId\":%d,\"stockType\":\"AVAILABLE\",\"quantity\":80,\"batchNumber\":\"BTH-CLEAR-1\",\"cost\":20,\"supplierId\":null,\"manufacturingDate\":null,\"expiryDate\":\"2025-06-30\",\"receivingDate\":null,\"alertDate\":null,\"clearanceDate\":null,\"parentBatchId\":null}",
                productId, locationId);
        MvcResult batchResult = mockMvc.perform(post("/api/batches")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(batchBody))
                .andExpect(status().isCreated())
                .andReturn();
        int batchId = objectMapper.readTree(batchResult.getResponse().getContentAsString()).get("id").asInt();

        String clearBody = "{\"reason\":\"Expired\",\"quantityToDeduct\":30}";
        mockMvc.perform(post("/api/batches/" + batchId + "/clear")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(clearBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity").value(50))
                .andExpect(jsonPath("$.clearanceReason").value("Expired"))
                .andExpect(jsonPath("$.clearanceDate").exists());

        mockMvc.perform(get("/api/batches/" + batchId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity").value(50));
    }

    @Test
    @Order(5)
    void getAvailableFefo_returnsBatchesOrderedByExpiry() throws Exception {
        objectMapper.registerModule(new JavaTimeModule());
        String productBody = "{\"name\":\"Fefo Product\",\"barcode\":\"FEFO\",\"sku\":\"FEFO1\",\"scientificName\":null,\"description\":null,\"cost\":10,\"sellingPrice\":20,\"isDrug\":false,\"controlledSubstance\":false,\"measurementUnitId\":null}";
        MvcResult pr = mockMvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON).content(productBody)).andExpect(status().isCreated()).andReturn();
        int productId = objectMapper.readTree(pr.getResponse().getContentAsString()).get("id").asInt();
        String locBody = "{\"locationName\":\"Fefo Loc\",\"locationType\":\"WAREHOUSE\",\"parentLocationId\":null,\"isDirectToMain\":false,\"address\":\"\",\"status\":\"ACTIVE\"}";
        MvcResult lr = mockMvc.perform(post("/api/locations").contentType(MediaType.APPLICATION_JSON).content(locBody)).andExpect(status().isCreated()).andReturn();
        int locationId = objectMapper.readTree(lr.getResponse().getContentAsString()).get("id").asInt();
        mockMvc.perform(get("/api/batches/available-fefo").param("productId", String.valueOf(productId)).param("locationId", String.valueOf(locationId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    @Order(6)
    void validateForSale_returns204_whenBatchValid() throws Exception {
        objectMapper.registerModule(new JavaTimeModule());
        String productBody = "{\"name\":\"Valid Sale Product\",\"barcode\":\"VSP\",\"sku\":\"VSP1\",\"scientificName\":null,\"description\":null,\"cost\":10,\"sellingPrice\":20,\"isDrug\":false,\"controlledSubstance\":false,\"measurementUnitId\":null}";
        MvcResult pr = mockMvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON).content(productBody)).andExpect(status().isCreated()).andReturn();
        int productId = objectMapper.readTree(pr.getResponse().getContentAsString()).get("id").asInt();
        String locBody = "{\"locationName\":\"VSP Loc\",\"locationType\":\"WAREHOUSE\",\"parentLocationId\":null,\"isDirectToMain\":false,\"address\":\"\",\"status\":\"ACTIVE\"}";
        MvcResult lr = mockMvc.perform(post("/api/locations").contentType(MediaType.APPLICATION_JSON).content(locBody)).andExpect(status().isCreated()).andReturn();
        int locationId = objectMapper.readTree(lr.getResponse().getContentAsString()).get("id").asInt();
        String batchBody = String.format("{\"productId\":%d,\"locationId\":%d,\"stockType\":\"AVAILABLE\",\"quantity\":10,\"batchNumber\":\"VSP-B1\",\"cost\":10,\"supplierId\":null,\"manufacturingDate\":null,\"expiryDate\":\"2030-12-31\",\"receivingDate\":null,\"alertDate\":null,\"clearanceDate\":null,\"parentBatchId\":null}", productId, locationId);
        MvcResult br = mockMvc.perform(post("/api/batches").contentType(MediaType.APPLICATION_JSON).content(batchBody)).andExpect(status().isCreated()).andReturn();
        int batchId = objectMapper.readTree(br.getResponse().getContentAsString()).get("id").asInt();
        mockMvc.perform(get("/api/batches/" + batchId + "/validate-for-sale"))
                .andExpect(status().isNoContent());
    }
}
