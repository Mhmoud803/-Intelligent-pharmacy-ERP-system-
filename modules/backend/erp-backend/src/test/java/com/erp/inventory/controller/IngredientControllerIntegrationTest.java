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
class IngredientControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void search_returnsArray() throws Exception {
        mockMvc.perform(get("/api/ingredients"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void create_thenGetAndDelete() throws Exception {
        String body = "{\"name\":\"Vitamin C\",\"description\":\"Ascorbic acid\",\"active\":true}";
        var createResult = mockMvc.perform(post("/api/ingredients")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Vitamin C"))
                .andExpect(jsonPath("$.id").isNumber())
                .andReturn();
        int id = objectMapper.readTree(createResult.getResponse().getContentAsString()).get("id").asInt();

        mockMvc.perform(get("/api/ingredients/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Vitamin C"));

        mockMvc.perform(patch("/api/ingredients/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Vitamin C Updated\",\"description\":\"Updated\",\"active\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Vitamin C Updated"));

        mockMvc.perform(delete("/api/ingredients/" + id))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/ingredients/" + id))
                .andExpect(status().isNotFound());
    }
}
