package com.school.tenant.security;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {

    @Test
    void shouldGenerateTokenAndExtractClaims() {
        JwtService jwtService = new JwtService();
        ReflectionTestUtils.setField(jwtService, "secretKey", "01234567890123456789012345678901");
        ReflectionTestUtils.setField(jwtService, "jwtExpiration", 60_000L);

        String token = jwtService.generateToken(15L, "tenant-a", "director", "SUPER_ADMIN");

        assertEquals(15L, jwtService.extractUserId(token));
        assertEquals("tenant-a", jwtService.extractTenantId(token));
        assertEquals("director", jwtService.extractUserName(token));
        assertEquals("SUPER_ADMIN", jwtService.extractRole(token));
    }

    @Test
    void shouldValidateTokenAgainstPrincipal() {
        JwtService jwtService = new JwtService();
        ReflectionTestUtils.setField(jwtService, "secretKey", "01234567890123456789012345678901");
        ReflectionTestUtils.setField(jwtService, "jwtExpiration", 60_000L);

        String token = jwtService.generateToken(7L, "tenant-b", "surveillant", "TEACHER");
        UserPrincipal matchingPrincipal = UserPrincipal.builder()
                .userId(7L)
                .tenantId("tenant-b")
                .userName("surveillant")
                .password("")
                .role("TEACHER")
                .build();
        UserPrincipal otherPrincipal = UserPrincipal.builder()
                .userId(8L)
                .tenantId("tenant-b")
                .userName("surveillant")
                .password("")
                .role("TEACHER")
                .build();

        assertTrue(jwtService.isTokenValid(token, matchingPrincipal));
        assertFalse(jwtService.isTokenValid(token, otherPrincipal));
    }
}
