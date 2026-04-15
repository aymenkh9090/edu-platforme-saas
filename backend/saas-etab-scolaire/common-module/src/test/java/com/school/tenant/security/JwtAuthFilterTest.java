package com.school.tenant.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import com.school.tenant.context.TenantContext;
import com.school.tenant.exception.UnauthorizedException;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class JwtAuthFilterTest {

    @AfterEach
    void tearDown() {
        TenantContext.clear();
        SecurityContextHolder.clearContext();
    }

    @Test
    void shouldSkipRequestWithoutBearerToken() throws ServletException, IOException {
        JwtService jwtService = Mockito.mock(JwtService.class);
        JwtAuthFilter filter = new JwtAuthFilter(jwtService);
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = Mockito.mock(FilterChain.class);

        filter.doFilterInternal(request, response, chain);

        verify(chain).doFilter(request, response);
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        assertNull(TenantContext.getCurrentTenant());
    }

    @Test
    void shouldAuthenticateAndPopulateContextDuringChainExecution() throws ServletException, IOException {
        JwtService jwtService = Mockito.mock(JwtService.class);
        JwtAuthFilter filter = new JwtAuthFilter(jwtService);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer valid-token");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = Mockito.mock(FilterChain.class);

        when(jwtService.extractUserId("valid-token")).thenReturn(5L);
        when(jwtService.extractTenantId("valid-token")).thenReturn("tenant-x");
        when(jwtService.extractRole("valid-token")).thenReturn("ADMIN_ETAB");
        when(jwtService.extractUserName("valid-token")).thenReturn("admin");
        when(jwtService.isTokenValid(eq("valid-token"), any(UserPrincipal.class))).thenReturn(true);

        doAnswer(invocation -> {
            assertEquals("tenant-x", TenantContext.getCurrentTenant());
            assertEquals(5L, TenantContext.getUserId());
            assertEquals("ADMIN_ETAB", TenantContext.getUserRole());
            assertTrue(SecurityContextHolder.getContext().getAuthentication() != null);
            return null;
        }).when(chain).doFilter(request, response);

        filter.doFilterInternal(request, response, chain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        assertNull(TenantContext.getCurrentTenant());
        assertNull(TenantContext.getUserId());
        assertNull(TenantContext.getUserRole());
    }

    @Test
    void shouldWrapJwtParsingErrors() {
        JwtService jwtService = Mockito.mock(JwtService.class);
        JwtAuthFilter filter = new JwtAuthFilter(jwtService);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer broken-token");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = Mockito.mock(FilterChain.class);

        when(jwtService.extractUserId("broken-token")).thenThrow(new IllegalArgumentException("bad token"));

        assertThrows(UnauthorizedException.class, () -> filter.doFilterInternal(request, response, chain));
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        assertNull(TenantContext.getCurrentTenant());
    }
}
