package com.school.tenant.security;

import com.school.tenant.entity.Role;
import com.school.tenant.entity.User;
import com.school.tenant.exception.TokenRefreshException;
import com.school.tenant.repository.RefreshTokenRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceTest {

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @InjectMocks
    private RefreshTokenService refreshTokenService;

    @Test
    void shouldCreateRefreshToken() {
        ReflectionTestUtils.setField(refreshTokenService, "refreshTokenExpiration", 604800000L);
        User user = User.builder().id(14L).role(Role.ENSEIGNANT).build();

        when(refreshTokenRepository.deleteByExpiryDateBefore(any(LocalDateTime.class))).thenReturn(0L);
        when(refreshTokenRepository.save(any(RefreshToken.class))).thenAnswer(invocation -> invocation.getArgument(0));

        RefreshToken result = refreshTokenService.createRefreshToken(user);

        assertEquals(user, result.getUser());
        assertFalse(result.getRevoked());
        assertTrue(result.getToken() != null && !result.getToken().isBlank());
    }

    @Test
    void shouldVerifyValidRefreshToken() {
        RefreshToken refreshToken = RefreshToken.builder()
                .token("valid")
                .revoked(Boolean.FALSE)
                .expiryDate(LocalDateTime.now().plusHours(2))
                .build();

        when(refreshTokenRepository.findByToken("valid")).thenReturn(Optional.of(refreshToken));

        RefreshToken result = refreshTokenService.verifyRefreshToken("valid");

        assertEquals(refreshToken, result);
    }

    @Test
    void shouldRejectExpiredRefreshToken() {
        RefreshToken refreshToken = RefreshToken.builder()
                .token("expired")
                .revoked(Boolean.FALSE)
                .expiryDate(LocalDateTime.now().minusMinutes(1))
                .build();

        when(refreshTokenRepository.findByToken("expired")).thenReturn(Optional.of(refreshToken));

        assertThrows(TokenRefreshException.class, () -> refreshTokenService.verifyRefreshToken("expired"));
    }

    @Test
    void shouldRevokeActiveTokensOfUser() {
        User user = User.builder().id(4L).build();
        RefreshToken token1 = RefreshToken.builder().token("t1").user(user).revoked(Boolean.FALSE).build();
        RefreshToken token2 = RefreshToken.builder().token("t2").user(user).revoked(Boolean.FALSE).build();

        when(refreshTokenRepository.findByUserAndRevokedFalse(user)).thenReturn(List.of(token1, token2));

        refreshTokenService.revokeActiveTokens(user);

        assertTrue(token1.getRevoked());
        assertTrue(token2.getRevoked());
        verify(refreshTokenRepository).save(token1);
        verify(refreshTokenRepository).save(token2);
    }

    @Test
    void shouldRevokeTokenByValue() {
        User user = User.builder().id(8L).build();
        RefreshToken token = RefreshToken.builder().token("token-x").user(user).revoked(Boolean.FALSE).build();

        when(refreshTokenRepository.findByToken("token-x")).thenReturn(Optional.of(token));

        refreshTokenService.revokeToken("token-x");

        assertTrue(token.getRevoked());
        verify(refreshTokenRepository).save(token);
    }

    @Test
    void shouldDeleteExpiredTokens() {
        when(refreshTokenRepository.deleteByExpiryDateBefore(any(LocalDateTime.class))).thenReturn(2L);

        refreshTokenService.deleteExpiredTokens();

        ArgumentCaptor<LocalDateTime> captor = ArgumentCaptor.forClass(LocalDateTime.class);
        verify(refreshTokenRepository).deleteByExpiryDateBefore(captor.capture());
        assertTrue(captor.getValue() != null);
    }
}
