package com.banban.ddeulgak.auth.application.service;

import com.banban.ddeulgak.auth.application.domain.RefreshToken;
import com.banban.ddeulgak.auth.application.port.in.LogoutCommand;
import com.banban.ddeulgak.auth.application.port.in.LogoutUseCase;
import com.banban.ddeulgak.auth.application.port.out.RefreshTokenRepository;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class LogoutService implements LogoutUseCase {

  private final RefreshTokenRepository refreshTokenRepository;

  @Override
  @Transactional
  public void logout(LogoutCommand command) {
    refreshTokenRepository.revoke(RefreshToken.hash(command.refreshToken()), Instant.now());
  }
}
