package com.school.tenant.service.impl;

import com.school.tenant.dto.request.LoginRequest;
import com.school.tenant.dto.request.RefreshTokenRequest;
import com.school.tenant.dto.response.JwtResponse;
import com.school.tenant.dto.response.RefreshTokenResponse;
import com.school.tenant.entity.Role;
import com.school.tenant.entity.Tenant;
import com.school.tenant.entity.User;
import com.school.tenant.exception.InvalidCredentialsException;
import com.school.tenant.exception.ResourceNotFoundException;
import com.school.tenant.exception.TenantInactiveException;
import com.school.tenant.repository.TenantRepository;
import com.school.tenant.repository.UserRepository;
import com.school.tenant.security.JwtTokenProvider;
import com.school.tenant.security.RefreshToken;
import com.school.tenant.security.RefreshTokenService;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private TenantRepository tenantRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtTokenProvider jwtTokenProvider;

    @Mock
    private RefreshTokenService refreshTokenService;

    @InjectMocks
    private AuthServiceImpl authService;

    @Test
    void shouldLoginAndReturnJwtResponse() {
        ReflectionTestUtils.setField(authService, "jwtExpiration", 900000L);
        Tenant tenant = Tenant.builder().id(3L).slug("tenant-a").actif(Boolean.TRUE).build();
        User user = User.builder()
                .id(7L)
                .tenantId(3L)
                .email("admin@school.tn")
                .password("hashed-password")
                .role(Role.ADMIN_ETAB)
                .actif(Boolean.TRUE)
                .build();
        RefreshToken refreshToken = RefreshToken.builder()
                .token("refresh-1")
                .user(user)
                .expiryDate(LocalDateTime.now().plusDays(1))
                .revoked(Boolean.FALSE)
                .build();

        when(tenantRepository.findBySlug("tenant-a")).thenReturn(Optional.of(tenant));
        when(userRepository.findByEmailAndTenantId("admin@school.tn", 3L)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("Password123", "hashed-password")).thenReturn(true);
        when(refreshTokenService.createRefreshToken(user)).thenReturn(refreshToken);
        when(jwtTokenProvider.generateToken(7L, "3", "admin@school.tn", "ADMIN_ETAB")).thenReturn("jwt-token");

        JwtResponse result = authService.login(LoginRequest.builder()
                .tenantSlug("Tenant-A")
                .email("Admin@school.tn")
                .password("Password123")
                .build());

        verify(refreshTokenService).revokeActiveTokens(user);
        assertEquals("jwt-token", result.getAccessToken());
        assertEquals("refresh-1", result.getRefreshToken());
        assertEquals(3L, result.getTenantId());
        assertEquals(7L, result.getUserId());
        assertEquals("ADMIN_ETAB", result.getRole());
    }

    @Test
    void shouldRejectLoginWhenTenantIsInactive() {
        Tenant tenant = Tenant.builder().id(3L).slug("tenant-a").actif(Boolean.FALSE).build();
        when(tenantRepository.findBySlug("tenant-a")).thenReturn(Optional.of(tenant));

        assertThrows(TenantInactiveException.class, () -> authService.login(LoginRequest.builder()
                .tenantSlug("tenant-a")
                .email("user@school.tn")
                .password("Password123")
                .build()));
    }

    @Test
    void shouldReturnFalseWhenTokenCannotBeValidated() {
        when(jwtTokenProvider.extractUserId("token")).thenThrow(new IllegalArgumentException("bad token"));

        assertFalse(authService.validateToken("token"));
    }

    @Test
    void shouldReturnTrueWhenTokenIsValid() {
        when(jwtTokenProvider.extractUserId("token")).thenReturn(5L);
        when(jwtTokenProvider.extractUserName("token")).thenReturn("user@school.tn");
        when(jwtTokenProvider.extractTenantId("token")).thenReturn("9");
        when(jwtTokenProvider.extractRole("token")).thenReturn("ENSEIGNANT");
        when(jwtTokenProvider.isTokenValid(any(), any())).thenReturn(true);

        assertTrue(authService.validateToken("token"));
    }

    @Test
    void shouldRotateRefreshToken() {
        ReflectionTestUtils.setField(authService, "jwtExpiration", 900000L);
        User user = User.builder()
                .id(11L)
                .tenantId(4L)
                .email("user@school.tn")
                .role(Role.ENSEIGNANT)
                .actif(Boolean.TRUE)
                .build();
        Tenant tenant = Tenant.builder().id(4L).slug("tenant-b").actif(Boolean.TRUE).build();
        RefreshToken currentToken = RefreshToken.builder()
                .token("old-token")
                .user(user)
                .expiryDate(LocalDateTime.now().plusDays(1))
                .revoked(Boolean.FALSE)
                .build();
        RefreshToken newToken = RefreshToken.builder()
                .token("new-token")
                .user(user)
                .expiryDate(LocalDateTime.now().plusDays(7))
                .revoked(Boolean.FALSE)
                .build();

        when(refreshTokenService.verifyRefreshToken("old-token")).thenReturn(currentToken);
        when(tenantRepository.findById(4L)).thenReturn(Optional.of(tenant));
        when(refreshTokenService.createRefreshToken(user)).thenReturn(newToken);
        when(jwtTokenProvider.generateToken(11L, "4", "user@school.tn", "ENSEIGNANT")).thenReturn("new-jwt");

        RefreshTokenResponse result = authService.refreshToken(RefreshTokenRequest.builder()
                .refreshToken("old-token")
                .build());

        assertTrue(currentToken.getRevoked());
        assertEquals("new-jwt", result.getAccessToken());
        assertEquals("new-token", result.getRefreshToken());
    }

    @Test
    void shouldThrowWhenRefreshTenantDoesNotExist() {
        User user = User.builder().id(1L).tenantId(99L).actif(Boolean.TRUE).role(Role.COMPTABLE).email("u@e.tn").build();
        RefreshToken token = RefreshToken.builder()
                .token("refresh")
                .user(user)
                .expiryDate(LocalDateTime.now().plusDays(1))
                .revoked(Boolean.FALSE)
                .build();

        when(refreshTokenService.verifyRefreshToken("refresh")).thenReturn(token);
        when(tenantRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> authService.refreshToken(
                RefreshTokenRequest.builder().refreshToken("refresh").build()
        ));
    }

    @Test
    void shouldRejectLoginWhenPasswordIsInvalid() {
        Tenant tenant = Tenant.builder().id(3L).slug("tenant-a").actif(Boolean.TRUE).build();
        User user = User.builder()
                .id(7L)
                .tenantId(3L)
                .email("admin@school.tn")
                .password("hashed-password")
                .role(Role.ADMIN_ETAB)
                .actif(Boolean.TRUE)
                .build();

        when(tenantRepository.findBySlug("tenant-a")).thenReturn(Optional.of(tenant));
        when(userRepository.findByEmailAndTenantId("admin@school.tn", 3L)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", "hashed-password")).thenReturn(false);

        assertThrows(InvalidCredentialsException.class, () -> authService.login(LoginRequest.builder()
                .tenantSlug("tenant-a")
                .email("admin@school.tn")
                .password("wrong")
                .build()));
    }
}
