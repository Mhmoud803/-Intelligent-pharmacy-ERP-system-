package com.erp.inventory.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration test for Inventory Dashboard API.
 * Low-stock count may be 0 if SQL schema differs in test DB.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class InventoryDashboardControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void getStats_returnsDashboardDto() throws Exception {
        mockMvc.perform(get("/api/inventory/dashboard/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalProducts").isNumber())
                .andExpect(jsonPath("$.lowStockCount").isNumber())
                .andExpect(jsonPath("$.nearExpiryCount").isNumber())
                .andExpect(jsonPath("$.totalInventoryValue").isNumber());
    }

    @Test
    void getStats_acceptsNearExpiryDaysParam() throws Exception {
        mockMvc.perform(get("/api/inventory/dashboard/stats?nearExpiryDays=30"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalProducts").exists());
    }
}
