package com.banban.ddeulgak.auth.application.service;

import com.banban.ddeulgak.auth.application.domain.SocialAccount;
import com.banban.ddeulgak.auth.application.domain.SocialProvider;
import com.banban.ddeulgak.auth.application.port.in.AuthErrorCode;
import com.banban.ddeulgak.auth.application.port.in.WithdrawCommand;
import com.banban.ddeulgak.auth.application.port.in.WithdrawUseCase;
import com.banban.ddeulgak.auth.application.port.out.AppleTokenRevoker;
import com.banban.ddeulgak.auth.application.port.out.RefreshTokenRepository;
import com.banban.ddeulgak.auth.application.port.out.SocialAccountRepository;
import com.banban.ddeulgak.common.domain.exception.BusinessException;
import com.banban.ddeulgak.user.application.port.in.WithdrawUserCommand;
import com.banban.ddeulgak.user.application.port.in.WithdrawUserUseCase;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class WithdrawService implements WithdrawUseCase {

  private final SocialAccountRepository socialAccountRepository;
  private final RefreshTokenRepository refreshTokenRepository;
  private final AppleTokenRevoker appleTokenRevoker;
  private final WithdrawUserUseCase withdrawUserUseCase;

  @Override
  @Transactional
  public void withdraw(WithdrawCommand command) {
    SocialAccount account =
        socialAccountRepository
            .findByUserId(command.userId())
            .orElseThrow(() ->
                new BusinessException(
                    AuthErrorCode.USER_NOT_REGISTERED, "No social account for this user"));
    if (account.provider() == SocialProvider.APPLE) {
      if (command.authorizationCode() == null) {
        throw new BusinessException(
            AuthErrorCode.AUTHORIZATION_CODE_REQUIRED,
            "Apple authorization code is required to withdraw");
      }
      appleTokenRevoker.revoke(command.authorizationCode(), account.providerUserId());
    }

    socialAccountRepository.deleteByUserId(command.userId());
    refreshTokenRepository.revokeAllByUserId(command.userId(), Instant.now());
    withdrawUserUseCase.withdraw(
        new WithdrawUserCommand(command.userId(), command.reasons(), command.detail()));
  }
}
