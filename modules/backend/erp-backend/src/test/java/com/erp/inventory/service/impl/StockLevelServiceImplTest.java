package com.erp.inventory.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.erp.inventory.dto.UpsertStockLevelRequest;
import com.erp.inventory.service.StockLevelService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration-style tests for StockLevelService validation.
 * Uses MockMvc to create product/location (avoids direct entity/shared enum use in test).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@WithMockUser(roles = "INVENTORY_MANAGER")
class StockLevelServiceImplTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private StockLevelService stockLevelService;

    @Test
    void create_throwsWhenOnHandQuantityNegative() throws Exception {
        int productId = createProduct();
        int locationId = createLocation();

        UpsertStockLevelRequest request = new UpsertStockLevelRequest(
                productId, locationId, "normal", -5, "FIFO");

        assertThatThrownBy(() -> stockLevelService.create(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("non-negative");
    }

    @Test
    void update_throwsWhenOnHandQuantityNegative() throws Exception {
        int productId = createProduct();
        int locationId = createLocation();
        UpsertStockLevelRequest createReq = new UpsertStockLevelRequest(
                productId, locationId, "normal", 10, "FIFO");
        var created = stockLevelService.create(createReq);

        UpsertStockLevelRequest updateReq = new UpsertStockLevelRequest(
                productId, locationId, "normal", -1, null);

        assertThatThrownBy(() -> stockLevelService.update(created.id(), updateReq))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("non-negative");
    }

    private int createProduct() throws Exception {
        String body = "{\"name\":\"P\",\"barcode\":\"P1\",\"sku\":\"S1\",\"scientificName\":null,\"description\":null,\"cost\":100,\"sellingPrice\":150,\"isDrug\":false,\"controlledSubstance\":false,\"measurementUnitId\":null,\"safetyStockMin\":null,\"reorderQuantity\":null}";
        var r = mockMvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andReturn();
        return objectMapper.readTree(r.getResponse().getContentAsString()).get("id").asInt();
    }

    private int createLocation() throws Exception {
        String body = "{\"locationName\":\"Loc\",\"locationType\":\"WAREHOUSE\",\"parentLocationId\":null,\"isDirectToMain\":false,\"address\":\"\",\"status\":\"ACTIVE\"}";
        var r = mockMvc.perform(post("/api/locations").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andReturn();
        return objectMapper.readTree(r.getResponse().getContentAsString()).get("id").asInt();
    }
}
