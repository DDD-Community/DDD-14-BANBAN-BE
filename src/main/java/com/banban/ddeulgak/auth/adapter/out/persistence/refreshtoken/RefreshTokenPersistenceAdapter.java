package com.banban.ddeulgak.auth.adapter.out.persistence.refreshtoken;

import com.banban.ddeulgak.auth.application.domain.RefreshToken;
import com.banban.ddeulgak.auth.application.port.out.RefreshTokenRepository;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class RefreshTokenPersistenceAdapter implements RefreshTokenRepository {

  private final RefreshTokenJpaRepository refreshTokenJpaRepository;

  @Override
  public void save(RefreshToken refreshToken) {
    refreshTokenJpaRepository.save(
        new RefreshTokenJpaEntity(
            refreshToken.userId(), refreshToken.tokenHash(), refreshToken.expiresAt()));
  }

  @Override
  public Optional<RefreshToken> findByTokenHash(String tokenHash) {
    return refreshTokenJpaRepository
        .findByTokenHash(tokenHash)
        .map(e -> new RefreshToken(e.getUserId(), e.getTokenHash(), e.getExpiresAt()));
  }

  @Override
  public boolean revoke(String tokenHash, Instant now) {
    return refreshTokenJpaRepository.revoke(tokenHash, now) == 1;
  }

  @Override
  public void revokeAllByUserId(UUID userId, Instant now) {
    refreshTokenJpaRepository.revokeAllByUserId(userId, now);
  }
}
