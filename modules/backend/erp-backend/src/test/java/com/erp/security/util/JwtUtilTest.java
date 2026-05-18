package com.erp.security.util;

import io.jsonwebtoken.security.SignatureException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JwtUtilTest {

    private JwtUtil jwtUtil;

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(jwtUtil, "secretString", "my-super-secret-key-that-is-at-least-32-characters-long!@#");
        ReflectionTestUtils.setField(jwtUtil, "expirationMs", 3600000L); // 1 hour
        jwtUtil.init();
    }

    @Test
    void testGenerateTokenAndExtractClaims() {
        String username = "testUser";
        List<String> roles = List.of("WAREHOUSE_CLERK", "INVENTORY_MANAGER");

        String token = jwtUtil.generateToken(username, roles);

        assertNotNull(token);
        assertEquals(username, jwtUtil.extractUsername(token));
        
        List<String> extractedRoles = jwtUtil.extractRoles(token);
        assertEquals(2, extractedRoles.size());
        assertTrue(extractedRoles.contains("WAREHOUSE_CLERK"));
        assertTrue(extractedRoles.contains("INVENTORY_MANAGER"));
    }

    @Test
    void testValidateCorrectToken() {
        String token = jwtUtil.generateToken("testUser", List.of("GENERAL_MANAGER"));
        assertTrue(jwtUtil.validateToken(token));
    }

    @Test
    void testHandleExpiredToken() throws InterruptedException {
        // Create an instance with 1ms expiration
        JwtUtil shortLivedJwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(shortLivedJwtUtil, "secretString", "my-super-secret-key-that-is-at-least-32-characters-long!@#");
        ReflectionTestUtils.setField(shortLivedJwtUtil, "expirationMs", 1L); // 1 ms
        shortLivedJwtUtil.init();

        String token = shortLivedJwtUtil.generateToken("testUser", List.of("GENERAL_MANAGER"));

        // Wait to ensure the token expires
        Thread.sleep(10);

        assertFalse(shortLivedJwtUtil.validateToken(token));
    }

    @Test
    void testHandleMalformedOrImproperlySignedToken() {
        String token = jwtUtil.generateToken("testUser", List.of("GENERAL_MANAGER"));
        
        // Tamper with the token
        String tamperedToken = token + "xyz";

        assertFalse(jwtUtil.validateToken(tamperedToken));
    }

    @Test
    void testInitializationFailsWithShortSecret() {
        JwtUtil invalidJwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(invalidJwtUtil, "secretString", "short-secret");
        
        Exception exception = assertThrows(IllegalArgumentException.class, invalidJwtUtil::init);
        assertTrue(exception.getMessage().contains("must be at least 32 characters long"));
    }
}
