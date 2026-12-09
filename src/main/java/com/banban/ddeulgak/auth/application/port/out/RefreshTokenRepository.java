package com.banban.ddeulgak.auth.application.port.out;

import com.banban.ddeulgak.auth.application.domain.RefreshToken;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface RefreshTokenRepository {

  void save(RefreshToken refreshToken);

  Optional<RefreshToken> findByTokenHash(String tokenHash);

  boolean revoke(String tokenHash, Instant now);

  void revokeAllByUserId(UUID userId, Instant now);
}
