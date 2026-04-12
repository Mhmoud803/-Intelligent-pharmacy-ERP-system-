package com.erp.inventory.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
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
 * Integration test for Stock Level API.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(roles = "INVENTORY_MANAGER")
class StockLevelControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void searchStockLevels_returnsList() throws Exception {
        mockMvc.perform(get("/api/stock-levels"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void createStockLevel_requiresProductAndLocation() throws Exception {
        String productBody = "{\"name\":\"SL Product\",\"barcode\":\"SL\",\"sku\":\"SL1\",\"scientificName\":null,\"description\":null,\"cost\":10,\"sellingPrice\":20,\"isDrug\":false,\"controlledSubstance\":false,\"measurementUnitId\":null,\"safetyStockMin\":null,\"reorderQuantity\":null}";
        MvcResult productResult = mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productBody))
                .andExpect(status().isCreated())
                .andReturn();
        int productId = objectMapper.readTree(productResult.getResponse().getContentAsString()).get("id").asInt();

        String locationBody = "{\"locationName\":\"SL Location\",\"locationType\":\"WAREHOUSE\",\"parentLocationId\":null,\"isDirectToMain\":false,\"address\":\"\",\"status\":\"ACTIVE\"}";
        MvcResult locationResult = mockMvc.perform(post("/api/locations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(locationBody))
                .andExpect(status().isCreated())
                .andReturn();
        int locationId = objectMapper.readTree(locationResult.getResponse().getContentAsString()).get("id").asInt();

        String slBody = String.format("{\"productId\":%d,\"locationId\":%d,\"stockType\":\"normal\",\"onHandQuantity\":50,\"dispatchMethod\":\"FIFO\"}", productId, locationId);
        mockMvc.perform(post("/api/stock-levels")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(slBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.onHandQuantity").value(50));

        mockMvc.perform(get("/api/stock-levels?productId=" + productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void createStockLevel_rejectsNegativeQuantity() throws Exception {
        String productBody = "{\"name\":\"Neg Product\",\"barcode\":\"NEG\",\"sku\":\"NEG1\",\"scientificName\":null,\"description\":null,\"cost\":10,\"sellingPrice\":20,\"isDrug\":false,\"controlledSubstance\":false,\"measurementUnitId\":null,\"safetyStockMin\":null,\"reorderQuantity\":null}";
        MvcResult productResult = mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productBody))
                .andExpect(status().isCreated())
                .andReturn();
        int productId = objectMapper.readTree(productResult.getResponse().getContentAsString()).get("id").asInt();
        String locationBody = "{\"locationName\":\"Neg Loc\",\"locationType\":\"STORE\",\"parentLocationId\":null,\"isDirectToMain\":false,\"address\":\"\",\"status\":\"ACTIVE\"}";
        MvcResult locationResult = mockMvc.perform(post("/api/locations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(locationBody))
                .andExpect(status().isCreated())
                .andReturn();
        int locationId = objectMapper.readTree(locationResult.getResponse().getContentAsString()).get("id").asInt();

        String slBody = String.format("{\"productId\":%d,\"locationId\":%d,\"stockType\":\"normal\",\"onHandQuantity\":-1,\"dispatchMethod\":\"FIFO\"}", productId, locationId);
        mockMvc.perform(post("/api/stock-levels")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(slBody))
                .andExpect(status().isBadRequest());
    }
}
