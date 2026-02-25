package com.erp.inventory.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(roles = "INVENTORY_MANAGER")
class BatchShelfAllocationControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void getAllocations_returnsArray() throws Exception {
        objectMapper.registerModule(new JavaTimeModule());
        int productId = createProduct();
        int locationId = createLocation();
        int batchId = createBatch(productId, locationId);

        mockMvc.perform(get("/api/batches/" + batchId + "/shelves"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void createAllocation_thenGetAndDelete() throws Exception {
        objectMapper.registerModule(new JavaTimeModule());
        int productId = createProduct();
        int locationId = createLocation();
        int batchId = createBatch(productId, locationId);
        int shelfId = createShelf(locationId);

        String body = "{\"shelfId\":" + shelfId + ",\"quantity\":50,\"threshold\":10}";
        var allocResult = mockMvc.perform(post("/api/batches/" + batchId + "/shelves")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.quantity").value(50))
                .andReturn();
        int allocationId = objectMapper.readTree(allocResult.getResponse().getContentAsString()).get("id").asInt();

        mockMvc.perform(get("/api/batches/" + batchId + "/shelves/" + allocationId))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/batches/" + batchId + "/shelves/" + allocationId))
                .andExpect(status().isNoContent());
    }

    private int createProduct() throws Exception {
        String body = "{\"name\":\"Alloc Product\",\"barcode\":\"AP\",\"sku\":\"AP1\",\"scientificName\":null,\"description\":null,\"cost\":10,\"sellingPrice\":20,\"isDrug\":false,\"controlledSubstance\":false,\"measurementUnitId\":null,\"safetyStockMin\":null,\"reorderQuantity\":null}";
        MvcResult r = mockMvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andReturn();
        return objectMapper.readTree(r.getResponse().getContentAsString()).get("id").asInt();
    }

    private int createLocation() throws Exception {
        String body = "{\"locationName\":\"Alloc Loc\",\"locationType\":\"WAREHOUSE\",\"parentLocationId\":null,\"isDirectToMain\":false,\"address\":\"\",\"status\":\"ACTIVE\"}";
        MvcResult r = mockMvc.perform(post("/api/locations").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andReturn();
        return objectMapper.readTree(r.getResponse().getContentAsString()).get("id").asInt();
    }

    private int createBatch(int productId, int locationId) throws Exception {
        String body = String.format("{\"productId\":%d,\"locationId\":%d,\"stockType\":\"AVAILABLE\",\"quantity\":100,\"batchNumber\":\"B-ALLOC\",\"cost\":10,\"supplierId\":null,\"manufacturingDate\":null,\"expiryDate\":\"2026-12-31\",\"receivingDate\":null,\"alertDate\":null,\"clearanceDate\":null,\"parentBatchId\":null}",
                productId, locationId);
        MvcResult r = mockMvc.perform(post("/api/batches").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andReturn();
        return objectMapper.readTree(r.getResponse().getContentAsString()).get("id").asInt();
    }

    private int createShelf(int locationId) throws Exception {
        String body = "{\"locationId\":" + locationId + ",\"onHandQty\":0,\"dispatchMethod\":\"FIFO\"}";
        MvcResult r = mockMvc.perform(post("/api/locations/" + locationId + "/shelves")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andReturn();
        return objectMapper.readTree(r.getResponse().getContentAsString()).get("id").asInt();
    }
}
