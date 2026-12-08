package com.banban.ddeulgak.auth.application.service;

import com.banban.ddeulgak.auth.application.domain.RefreshToken;
import com.banban.ddeulgak.auth.application.port.in.AuthErrorCode;
import com.banban.ddeulgak.auth.application.port.in.AuthTokenResult;
import com.banban.ddeulgak.auth.application.port.in.RefreshTokenCommand;
import com.banban.ddeulgak.auth.application.port.in.RefreshTokenUseCase;
import com.banban.ddeulgak.auth.application.port.out.RefreshTokenRepository;
import com.banban.ddeulgak.common.domain.exception.BusinessException;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class RefreshTokenService implements RefreshTokenUseCase {

  private final RefreshTokenRepository refreshTokenRepository;
  private final TokenPairIssuer tokenPairIssuer;

  @Override
  @Transactional(noRollbackFor = BusinessException.class)
  public AuthTokenResult refresh(RefreshTokenCommand command) {
    Instant now = Instant.now();
    String tokenHash = RefreshToken.hash(command.refreshToken());
    RefreshToken token =
        refreshTokenRepository
            .findByTokenHash(tokenHash)
            .orElseThrow(() -> invalid("Unknown refresh token"));
    if (token.isExpiredAt(now)) {
      throw invalid("Expired refresh token");
    }
    if (!refreshTokenRepository.revoke(tokenHash, now)) {
      refreshTokenRepository.revokeAllByUserId(token.userId(), now);
      throw invalid("Reused refresh token");
    }
    return tokenPairIssuer.issue(token.userId());
  }

  private static BusinessException invalid(String message) {
    return new BusinessException(AuthErrorCode.INVALID_REFRESH_TOKEN, message);
  }
}
