package com.school.tenant.security;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class JwtTokenProvider {

    private final JwtService jwtService;

    public String generateToken(Long userId, String tenantId, String userName, String role) {
        return jwtService.generateToken(userId, tenantId, userName, role);
    }

    public Long extractUserId(String token) {
        return jwtService.extractUserId(token);
    }

    public String extractTenantId(String token) {
        return jwtService.extractTenantId(token);
    }

    public String extractRole(String token) {
        return jwtService.extractRole(token);
    }

    public String extractUserName(String token) {
        return jwtService.extractUserName(token);
    }

    public boolean isTokenValid(String token, UserPrincipal principal) {
        return jwtService.isTokenValid(token, principal);
    }
}
