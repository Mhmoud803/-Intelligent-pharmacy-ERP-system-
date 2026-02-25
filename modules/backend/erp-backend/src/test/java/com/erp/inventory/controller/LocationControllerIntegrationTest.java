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

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration test for Location API with in-memory H2.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(roles = "INVENTORY_MANAGER")
class LocationControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void createLocation_thenGetAndList() throws Exception {
        String body = "{\"locationName\":\"Main Warehouse\",\"locationType\":\"WAREHOUSE\",\"parentLocationId\":null,\"isDirectToMain\":true,\"address\":\"City\",\"status\":\"ACTIVE\"}";

        mockMvc.perform(post("/api/locations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.locationName").value("Main Warehouse"))
                .andExpect(jsonPath("$.id").isNumber());

        mockMvc.perform(get("/api/locations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))));
    }

    @Test
    void getLocation_returns404_whenNotFound() throws Exception {
        mockMvc.perform(get("/api/locations/99999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void updateAndDeleteLocation() throws Exception {
        String createBody = "{\"locationName\":\"To Update Loc\",\"locationType\":\"STORE\",\"parentLocationId\":null,\"isDirectToMain\":false,\"address\":\"\",\"status\":\"ACTIVE\"}";
        var createResult = mockMvc.perform(post("/api/locations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isCreated())
                .andReturn();
        int id = objectMapper.readTree(createResult.getResponse().getContentAsString()).get("id").asInt();

        String updateBody = "{\"locationName\":\"Updated Location\",\"locationType\":\"STORE\",\"parentLocationId\":null,\"isDirectToMain\":false,\"address\":\"New Address\",\"status\":\"ACTIVE\"}";
        mockMvc.perform(patch("/api/locations/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.locationName").value("Updated Location"));

        mockMvc.perform(delete("/api/locations/" + id))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/locations/" + id))
                .andExpect(status().isNotFound());
    }
}
