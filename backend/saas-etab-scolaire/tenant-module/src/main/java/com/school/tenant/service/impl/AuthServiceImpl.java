package com.school.tenant.service.impl;

import com.school.tenant.dto.request.LoginRequest;
import com.school.tenant.dto.request.RefreshTokenRequest;
import com.school.tenant.dto.response.JwtResponse;
import com.school.tenant.dto.response.RefreshTokenResponse;
import com.school.tenant.entity.Tenant;
import com.school.tenant.entity.User;
import com.school.tenant.exception.InvalidCredentialsException;
import com.school.tenant.exception.ResourceNotFoundException;
import com.school.tenant.exception.TenantInactiveException;
import com.school.tenant.repository.TenantRepository;
import com.school.tenant.repository.UserRepository;
import com.school.tenant.service.AuthService;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.school.tenant.security.JwtTokenProvider;
import com.school.tenant.security.RefreshToken;
import com.school.tenant.security.RefreshTokenService;
import com.school.tenant.security.UserPrincipal;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthServiceImpl implements AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthServiceImpl.class);

    private final TenantRepository tenantRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final RefreshTokenService refreshTokenService;

    @Value("${jwt.expiration:900000}")
    private long jwtExpiration;

    @Override
    @Transactional
    public JwtResponse login(LoginRequest request) {
        Tenant tenant = validateTenant(request.getTenantSlug());
        User user = userRepository.findByEmailAndTenantId(normalizeEmail(request.getEmail()), tenant.getId())
                .orElseThrow(InvalidCredentialsException::new);

        if (!Boolean.TRUE.equals(user.getActif()) || !passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            log.warn("Tentative de login invalide pour email={} tenantId={}", request.getEmail(), tenant.getId());
            throw new InvalidCredentialsException();
        }

        refreshTokenService.revokeActiveTokens(user);
        RefreshToken refreshToken = refreshTokenService.createRefreshToken(user);
        JwtResponse response = buildAuthResponse(user, tenant.getId(), refreshToken.getToken());
        log.info("Login reussi pour userId={} tenantId={} role={}", user.getId(), tenant.getId(), user.getRole());
        return response;
    }

    @Override
    public boolean validateToken(String token) {
        try {
            Long userId = jwtTokenProvider.extractUserId(token);
            String email = jwtTokenProvider.extractUserName(token);
            String tenantId = jwtTokenProvider.extractTenantId(token);
            String role = jwtTokenProvider.extractRole(token);
            if (userId == null || email == null || tenantId == null || role == null) {
                return false;
            }

            UserPrincipal principal = UserPrincipal.builder()
                    .userId(userId)
                    .tenantId(tenantId)
                    .userName(email)
                    .password("")
                    .role(role)
                    .build();
            log.debug("Validation du token pour userId={} tenantId={}", userId, tenantId);
            return jwtTokenProvider.isTokenValid(token, principal);
        } catch (JwtException | IllegalArgumentException exception) {
            log.debug("Validation de token en echec: {}", exception.getMessage());
            return false;
        }
    }

    @Override
    @Transactional
    public RefreshTokenResponse refreshToken(RefreshTokenRequest request) {
        RefreshToken currentToken = refreshTokenService.verifyRefreshToken(request.getRefreshToken());
        currentToken.setRevoked(Boolean.TRUE);

        User user = currentToken.getUser();
        Tenant tenant = tenantRepository.findById(user.getTenantId())
                .orElseThrow(() -> new ResourceNotFoundException("Tenant introuvable pour l'id: " + user.getTenantId()));
        validateActiveTenant(tenant);
        if (!Boolean.TRUE.equals(user.getActif())) {
            throw new InvalidCredentialsException();
        }

        RefreshToken rotatedToken = refreshTokenService.createRefreshToken(user);
        log.info("Refresh token effectue pour userId={} tenantId={}", user.getId(), tenant.getId());
        return buildRefreshResponse(user, tenant.getId(), rotatedToken.getToken());
    }

    @Override
    @Transactional
    public void revokeRefreshToken(String refreshToken) {
        refreshTokenService.revokeToken(refreshToken);
        log.info("Logout effectue, refresh token invalide");
    }

    private Tenant validateTenant(String tenantSlug) {
        Tenant tenant = tenantRepository.findBySlug(normalizeSlug(tenantSlug))
                .orElseThrow(() -> new ResourceNotFoundException("Tenant introuvable pour le slug: " + tenantSlug));
        validateActiveTenant(tenant);
        return tenant;
    }

    private void validateActiveTenant(Tenant tenant) {
        if (!Boolean.TRUE.equals(tenant.getActif())) {
            log.warn("Tentative de login avec tenant inactif: {}", tenant.getSlug());
            throw new TenantInactiveException(tenant.getSlug());
        }
    }

    private JwtResponse buildAuthResponse(User user, Long tenantId, String refreshToken) {
        String accessToken = jwtTokenProvider.generateToken(
                user.getId(),
                tenantId.toString(),
                user.getEmail(),
                user.getRole().name()
        );
        log.debug("Generation JWT pour userId={} tenantId={}", user.getId(), tenantId);
        return JwtResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .expiresIn(jwtExpiration / 1000)
                .tokenType("Bearer")
                .tenantId(tenantId)
                .userId(user.getId())
                .role(user.getRole().name())
                .email(user.getEmail())
                .build();
    }

    private RefreshTokenResponse buildRefreshResponse(User user, Long tenantId, String refreshToken) {
        String accessToken = jwtTokenProvider.generateToken(
                user.getId(),
                tenantId.toString(),
                user.getEmail(),
                user.getRole().name()
        );
        return RefreshTokenResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .expiresIn(jwtExpiration / 1000)
                .tokenType("Bearer")
                .build();
    }

    private String normalizeSlug(String slug) {
        return slug == null ? null : slug.trim().toLowerCase();
    }

    private String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase();
    }
}
