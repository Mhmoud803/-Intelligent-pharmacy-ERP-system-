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

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(roles = "INVENTORY_MANAGER")
class ShelfControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void getShelvesByLocation_returnsArray() throws Exception {
        String locBody = "{\"locationName\":\"Shelf Test Loc\",\"locationType\":\"WAREHOUSE\",\"parentLocationId\":null,\"isDirectToMain\":false,\"address\":\"\",\"status\":\"ACTIVE\"}";
        var locResult = mockMvc.perform(post("/api/locations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(locBody))
                .andExpect(status().isCreated())
                .andReturn();
        int locationId = objectMapper.readTree(locResult.getResponse().getContentAsString()).get("id").asInt();

        mockMvc.perform(get("/api/locations/" + locationId + "/shelves"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void createShelf_thenGetAndDelete() throws Exception {
        String locBody = "{\"locationName\":\"Shelf Create Loc\",\"locationType\":\"STORE\",\"parentLocationId\":null,\"isDirectToMain\":false,\"address\":\"\",\"status\":\"ACTIVE\"}";
        var locResult = mockMvc.perform(post("/api/locations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(locBody))
                .andExpect(status().isCreated())
                .andReturn();
        int locationId = objectMapper.readTree(locResult.getResponse().getContentAsString()).get("id").asInt();

        String shelfBody = "{\"locationId\":" + locationId + ",\"onHandQty\":0,\"dispatchMethod\":\"FIFO\"}";
        var shelfResult = mockMvc.perform(post("/api/locations/" + locationId + "/shelves")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(shelfBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andReturn();
        int shelfId = objectMapper.readTree(shelfResult.getResponse().getContentAsString()).get("id").asInt();

        mockMvc.perform(get("/api/shelves/" + shelfId))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/shelves/" + shelfId))
                .andExpect(status().isNoContent());
    }
}
