package com.school.tenant.repository;

import com.school.tenant.entity.User;
import com.school.tenant.security.RefreshToken;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    Optional<RefreshToken> findByToken(String token);

    List<RefreshToken> findByUserAndRevokedFalse(User user);

    long deleteByExpiryDateBefore(LocalDateTime now);
}
