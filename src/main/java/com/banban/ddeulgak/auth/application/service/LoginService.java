package com.banban.ddeulgak.auth.application.service;

import com.banban.ddeulgak.auth.application.domain.SocialAccount;
import com.banban.ddeulgak.auth.application.domain.SocialProvider;
import com.banban.ddeulgak.auth.application.domain.UserNotRegisteredException;
import com.banban.ddeulgak.auth.application.port.in.AuthTokenResult;
import com.banban.ddeulgak.auth.application.port.in.LoginCommand;
import com.banban.ddeulgak.auth.application.port.in.LoginUseCase;
import com.banban.ddeulgak.auth.application.port.out.AccessTokenIssuer;
import com.banban.ddeulgak.auth.application.port.out.SocialAccountRepository;
import com.banban.ddeulgak.auth.application.port.out.SocialTokenVerifier;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class LoginService implements LoginUseCase {

  private final SocialTokenVerifier socialTokenVerifier;
  private final SocialAccountRepository socialAccountRepository;
  private final AccessTokenIssuer accessTokenIssuer;

  @Override
  @Transactional(readOnly = true)
  public AuthTokenResult login(LoginCommand command) {
    SocialProvider provider = SocialProvider.valueOf(command.provider());
    String providerUserId = socialTokenVerifier.verify(provider, command.idToken());
    SocialAccount account =
        socialAccountRepository
            .findByProviderAndProviderUserId(provider, providerUserId)
            .orElseThrow(() -> new UserNotRegisteredException(provider));
    return new AuthTokenResult(accessTokenIssuer.issue(account.userId()));
  }
}
