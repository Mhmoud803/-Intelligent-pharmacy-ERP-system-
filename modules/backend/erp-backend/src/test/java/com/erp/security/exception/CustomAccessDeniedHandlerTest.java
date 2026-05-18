package com.erp.security.exception;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class CustomAccessDeniedHandlerTest {

    private CustomAccessDeniedHandler handler;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        handler = new CustomAccessDeniedHandler();
        objectMapper = new ObjectMapper();
    }

    @Test
    void testHandleWrites403Response() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setServletPath("/api/admin");
        
        MockHttpServletResponse response = new MockHttpServletResponse();
        AccessDeniedException exception = new AccessDeniedException("Access is denied");

        handler.handle(request, response, exception);

        assertEquals(403, response.getStatus());
        assertEquals("application/json", response.getContentType());

        Map<String, Object> body = objectMapper.readValue(response.getContentAsByteArray(), new TypeReference<>() {});
        
        assertNotNull(body.get("timestamp"));
        assertEquals(403, body.get("status"));
        assertEquals("Forbidden", body.get("error"));
        assertEquals("You do not have the necessary permissions to access this resource.", body.get("message"));
        assertEquals("/api/admin", body.get("path"));
    }
}
