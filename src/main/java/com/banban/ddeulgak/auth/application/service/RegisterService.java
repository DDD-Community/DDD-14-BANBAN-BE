package com.banban.ddeulgak.auth.application.service;

import com.banban.ddeulgak.auth.application.domain.SocialAccount;
import com.banban.ddeulgak.auth.application.domain.SocialProvider;
import com.banban.ddeulgak.auth.application.port.in.AuthErrorCode;
import com.banban.ddeulgak.auth.application.port.in.AuthTokenResult;
import com.banban.ddeulgak.auth.application.port.in.RegisterCommand;
import com.banban.ddeulgak.auth.application.port.in.RegisterUseCase;
import com.banban.ddeulgak.auth.application.port.out.SocialAccountRepository;
import com.banban.ddeulgak.auth.application.port.out.SocialTokenVerifier;
import com.banban.ddeulgak.common.domain.exception.BusinessException;
import com.banban.ddeulgak.user.application.port.in.RegisterUserCommand;
import com.banban.ddeulgak.user.application.port.in.RegisterUserUseCase;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class RegisterService implements RegisterUseCase {

  private final SocialTokenVerifier socialTokenVerifier;
  private final SocialAccountRepository socialAccountRepository;
  private final RegisterUserUseCase registerUserUseCase;
  private final TokenPairIssuer tokenPairIssuer;

  @Override
  @Transactional
  public AuthTokenResult register(RegisterCommand command) {
    SocialProvider provider = SocialProvider.valueOf(command.provider());
    String providerUserId = socialTokenVerifier.verify(provider, command.idToken());
    if (socialAccountRepository
        .findByProviderAndProviderUserId(provider, providerUserId)
        .isPresent()) {
      throw new BusinessException(
          AuthErrorCode.ALREADY_REGISTERED,
          "A user is already registered with this " + provider + " account");
    }

    UUID userId =
        registerUserUseCase
            .register(
                new RegisterUserCommand(
                    command.interestCategory(),
                    command.ideaType(),
                    command.notificationTime(),
                    command.pushEnabled()))
            .userId();
    socialAccountRepository.save(new SocialAccount(userId, provider, providerUserId));
    return tokenPairIssuer.issue(userId);
  }
}
