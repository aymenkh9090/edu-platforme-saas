package com.school.tenant.security;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import com.school.tenant.context.TenantContext;
import com.school.tenant.exception.UnauthorizedException;

import java.io.IOException;

@Component
@RequiredArgsConstructor
@Slf4j
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtService jwtService;

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain) throws ServletException, IOException {
        try {
            String authHeader = request.getHeader("Authorization");
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                filterChain.doFilter(request, response);
                return;
            }

            String jwt = authHeader.substring(7);
            Long userId = jwtService.extractUserId(jwt);
            String tenantId = jwtService.extractTenantId(jwt);
            String role = jwtService.extractRole(jwt);
            String userName = jwtService.extractUserName(jwt);

            if (userId != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                UserPrincipal userPrincipal = UserPrincipal.builder()
                        .userId(userId)
                        .tenantId(tenantId)
                        .userName(userName)
                        .role(role)
                        .password("")
                        .build();

                if (jwtService.isTokenValid(jwt, userPrincipal)) {
                    TenantContext.setCurrentTenant(tenantId);
                    TenantContext.setUserId(userId);
                    TenantContext.setUserRole(role);

                    log.debug("Tenant context set: tenantId={}, userId={}, role={}", tenantId, userId, role);

                    UsernamePasswordAuthenticationToken authToken =
                            new UsernamePasswordAuthenticationToken(
                                    userPrincipal,
                                    null,
                                    userPrincipal.getAuthorities()
                            );
                    authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(authToken);
                }
            }

            filterChain.doFilter(request, response);
        } catch (JwtException | IllegalArgumentException exception) {
            throw new UnauthorizedException("Invalid or expired JWT token", exception);
        } finally {
            TenantContext.clear();
            SecurityContextHolder.clearContext();
        }
    }
}
