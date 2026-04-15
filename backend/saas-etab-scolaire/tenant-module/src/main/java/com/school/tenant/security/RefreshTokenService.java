package com.school.tenant.security;

import com.school.tenant.entity.User;
import com.school.tenant.exception.TokenRefreshException;
import com.school.tenant.repository.RefreshTokenRepository;
import java.time.LocalDateTime;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RefreshTokenService {

    private static final Logger log = LoggerFactory.getLogger(RefreshTokenService.class);

    private final RefreshTokenRepository refreshTokenRepository;

    @Value("${refresh-token.expiration:604800000}")
    private long refreshTokenExpiration;

    @Transactional
    public RefreshToken createRefreshToken(User user) {
        deleteExpiredTokens();
        RefreshToken refreshToken = refreshTokenRepository.save(RefreshToken.builder()
                .token(UUID.randomUUID().toString())
                .user(user)
                .expiryDate(LocalDateTime.now().plusSeconds(refreshTokenExpiration / 1000))
                .revoked(Boolean.FALSE)
                .build());
        log.info("Refresh token cree pour userId={}", user.getId());
        return refreshToken;
    }

    public RefreshToken verifyRefreshToken(String token) {
        RefreshToken refreshToken = refreshTokenRepository.findByToken(token)
                .orElseThrow(() -> new TokenRefreshException("Refresh token introuvable"));
        if (Boolean.TRUE.equals(refreshToken.getRevoked())) {
            throw new TokenRefreshException("Refresh token revoque");
        }
        if (refreshToken.getExpiryDate().isBefore(LocalDateTime.now())) {
            throw new TokenRefreshException("Refresh token expire");
        }
        return refreshToken;
    }

    @Transactional
    public void revokeToken(String token) {
        refreshTokenRepository.findByToken(token).ifPresent(refreshToken -> {
            refreshToken.setRevoked(Boolean.TRUE);
            refreshTokenRepository.save(refreshToken);
            log.info("Refresh token revoque pour userId={}", refreshToken.getUser().getId());
        });
    }

    @Transactional
    public void revokeActiveTokens(User user) {
        refreshTokenRepository.findByUserAndRevokedFalse(user).forEach(refreshToken -> {
            refreshToken.setRevoked(Boolean.TRUE);
            refreshTokenRepository.save(refreshToken);
        });
    }

    @Transactional
    public void deleteExpiredTokens() {
        long deleted = refreshTokenRepository.deleteByExpiryDateBefore(LocalDateTime.now());
        if (deleted > 0) {
            log.info("Suppression de {} refresh tokens expires", deleted);
        }
    }
}
