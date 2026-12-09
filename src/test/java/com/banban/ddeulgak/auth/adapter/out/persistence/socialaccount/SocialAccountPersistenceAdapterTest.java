package com.banban.ddeulgak.auth.adapter.out.persistence.socialaccount;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.banban.ddeulgak.IntegrationTest;
import com.banban.ddeulgak.auth.application.domain.SocialAccount;
import com.banban.ddeulgak.auth.application.domain.SocialProvider;
import com.banban.ddeulgak.auth.application.port.in.AuthErrorCode;
import com.banban.ddeulgak.auth.application.port.out.SocialAccountRepository;
import com.banban.ddeulgak.common.domain.exception.BusinessException;
import com.banban.ddeulgak.user.application.port.in.RegisterUserCommand;
import com.banban.ddeulgak.user.application.port.in.RegisterUserUseCase;
import java.time.LocalTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

@IntegrationTest
class SocialAccountPersistenceAdapterTest {

  @Autowired SocialAccountRepository socialAccountRepository;
  @Autowired RegisterUserUseCase registerUserUseCase;

  @Test
  void savingDuplicateSocialAccountThrowsAlreadyRegistered() {
    UUID userId =
        registerUserUseCase
            .register(new RegisterUserCommand("FOOD", "MEME_TREND", LocalTime.of(9, 0), true))
            .userId();
    var account = new SocialAccount(userId, SocialProvider.APPLE, UUID.randomUUID().toString());
    socialAccountRepository.save(account);

    assertThatThrownBy(() -> socialAccountRepository.save(account))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode")
        .isEqualTo(AuthErrorCode.ALREADY_REGISTERED);
  }
}
