package com.banban.ddeulgak.auth.application.service;

import com.banban.ddeulgak.auth.application.domain.RefreshToken;
import com.banban.ddeulgak.auth.application.port.in.AuthTokenResult;
import com.banban.ddeulgak.auth.application.port.out.AccessTokenIssuer;
import com.banban.ddeulgak.auth.application.port.out.RefreshTokenRepository;
import com.banban.ddeulgak.common.config.JwtProperties;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class TokenPairIssuer {

  private static final SecureRandom RANDOM = new SecureRandom();

  private final AccessTokenIssuer accessTokenIssuer;
  private final RefreshTokenRepository refreshTokenRepository;
  private final JwtProperties jwtProperties;

  AuthTokenResult issue(UUID userId) {
    byte[] bytes = new byte[32];
    RANDOM.nextBytes(bytes);
    String rawRefreshToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

    refreshTokenRepository.save(
        new RefreshToken(
            userId,
            RefreshToken.hash(rawRefreshToken),
            Instant.now().plus(jwtProperties.refreshTokenTtl())));
    return new AuthTokenResult(accessTokenIssuer.issue(userId), rawRefreshToken);
  }
}
