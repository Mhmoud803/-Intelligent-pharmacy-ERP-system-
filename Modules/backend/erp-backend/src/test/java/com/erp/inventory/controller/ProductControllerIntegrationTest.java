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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration test for Product API with in-memory H2.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(roles = "INVENTORY_MANAGER")
class ProductControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void createProduct_returns201AndBody() throws Exception {
        String body = """
            {"name":"Test Product","barcode":"BAR","sku":"SKU1","scientificName":null,"description":null,"cost":100,"sellingPrice":150,"isDrug":false,"controlledSubstance":false,"measurementUnitId":null}
            """;

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Test Product"))
                .andExpect(jsonPath("$.id").isNumber());
    }

    @Test
    void getProduct_returns404_whenNotFound() throws Exception {
        mockMvc.perform(get("/api/products/99999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void searchProducts_returnsPage() throws Exception {
        mockMvc.perform(get("/api/products?page=0&size=5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.totalElements").exists());
    }

    @Test
    void getProductByName_returnsProduct_whenExists() throws Exception {
        String create = "{\"name\":\"ByName Product\",\"barcode\":\"BN\",\"sku\":\"BN1\",\"scientificName\":null,\"description\":null,\"cost\":10,\"sellingPrice\":20,\"isDrug\":false,\"controlledSubstance\":false,\"measurementUnitId\":null}";
        mockMvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON).content(create)).andExpect(status().isCreated());
        mockMvc.perform(get("/api/products/by-name").param("name", "ByName Product"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("ByName Product"));
    }

    @Test
    void getProductDetail_returnsDetailWithStockAndBatches() throws Exception {
        String create = "{\"name\":\"Detail Product\",\"barcode\":\"DP\",\"sku\":\"DP1\",\"scientificName\":null,\"description\":null,\"cost\":5,\"sellingPrice\":10,\"isDrug\":false,\"controlledSubstance\":false,\"measurementUnitId\":null}";
        String res = mockMvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON).content(create))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        int id = objectMapper.readTree(res).get("id").asInt();
        mockMvc.perform(get("/api/products/" + id + "/detail"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.product").exists())
                .andExpect(jsonPath("$.stockPerLocation").isArray())
                .andExpect(jsonPath("$.batchSummary").isArray());
    }
}
