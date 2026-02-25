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
class MeasurementUnitControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void list_returnsArray() throws Exception {
        mockMvc.perform(get("/api/measurement-units"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void create_thenGetAndDelete() throws Exception {
        String body = "{\"name\":\"Tablet\",\"code\":\"TAB\",\"isBaseUnit\":true,\"conversionFactor\":null,\"description\":\"Tablets\"}";
        var createResult = mockMvc.perform(post("/api/measurement-units")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Tablet"))
                .andExpect(jsonPath("$.id").isNumber())
                .andReturn();
        int id = objectMapper.readTree(createResult.getResponse().getContentAsString()).get("id").asInt();

        mockMvc.perform(get("/api/measurement-units/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Tablet"));

        String updateBody = "{\"name\":\"Tablets\",\"code\":\"TAB\",\"isBaseUnit\":true,\"conversionFactor\":null,\"description\":\"Updated\"}";
        mockMvc.perform(patch("/api/measurement-units/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Tablets"));

        mockMvc.perform(delete("/api/measurement-units/" + id))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/measurement-units/" + id))
                .andExpect(status().isNotFound());
    }
}
