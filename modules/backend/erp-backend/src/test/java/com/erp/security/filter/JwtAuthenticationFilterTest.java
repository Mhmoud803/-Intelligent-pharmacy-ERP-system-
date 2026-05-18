package com.erp.security.filter;

import com.erp.security.util.JwtUtil;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

    @Mock
    private JwtUtil jwtUtil;

    @Mock
    private FilterChain filterChain;

    @InjectMocks
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    private MockHttpServletRequest request;
    private MockHttpServletResponse response;

    @BeforeEach
    void setUp() {
        request = new MockHttpServletRequest();
        response = new MockHttpServletResponse();
        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void testCaseA_NoToken() throws Exception {
        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        // Verify filter chain continues
        verify(filterChain, times(1)).doFilter(request, response);

        // Verify SecurityContext remains empty
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verifyNoInteractions(jwtUtil);
    }

    @Test
    void testCaseB_InvalidToken() throws Exception {
        String token = "invalid.token.here";
        request.addHeader("Authorization", "Bearer " + token);

        when(jwtUtil.validateToken(token)).thenReturn(false);

        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        // Verify filter chain continues
        verify(filterChain, times(1)).doFilter(request, response);

        // Verify SecurityContext remains empty
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void testCaseC_ValidToken() throws Exception {
        String token = "valid.token.here";
        request.addHeader("Authorization", "Bearer " + token);

        when(jwtUtil.validateToken(token)).thenReturn(true);
        when(jwtUtil.extractUsername(token)).thenReturn("testAdmin");
        when(jwtUtil.extractRoles(token)).thenReturn(List.of("GENERAL_MANAGER"));

        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        // Verify filter chain continues
        verify(filterChain, times(1)).doFilter(request, response);

        // Verify SecurityContext is populated correctly
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(authentication);
        assertEquals("testAdmin", authentication.getPrincipal());
        assertEquals(1, authentication.getAuthorities().size());
        assertTrue(authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_GENERAL_MANAGER")));
    }
    
    @Test
    void testExceptionDuringParsing() throws Exception {
        String token = "crashing.token.here";
        request.addHeader("Authorization", "Bearer " + token);

        when(jwtUtil.validateToken(token)).thenThrow(new RuntimeException("Parsing error"));

        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        // Verify filter chain continues
        verify(filterChain, times(1)).doFilter(request, response);

        // Verify SecurityContext remains empty
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }
}
