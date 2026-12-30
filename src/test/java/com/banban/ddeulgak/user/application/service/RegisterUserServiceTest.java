package com.banban.ddeulgak.user.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.banban.ddeulgak.IntegrationTest;
import com.banban.ddeulgak.user.application.domain.UserPreference;
import com.banban.ddeulgak.user.application.port.in.RegisterUserCommand;
import com.banban.ddeulgak.user.application.port.in.RegisterUserUseCase;
import com.banban.ddeulgak.user.application.port.out.UserPreferenceRepository;
import java.time.LocalTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

@IntegrationTest
class RegisterUserServiceTest {

  @Autowired RegisterUserUseCase registerUserUseCase;
  @Autowired UserPreferenceRepository userPreferenceRepository;

  @Test
  void registersUserWithDefaultNotificationTime() {
    var result = registerUserUseCase.register(new RegisterUserCommand(false));

    assertThat(userPreferenceRepository.findByUserId(result.userId()))
        .contains(new UserPreference(result.userId(), LocalTime.of(8, 0), false, true, null, null));
  }

  @Test
  void issuesTimeOrderedUserId() {
    var result = registerUserUseCase.register(new RegisterUserCommand(false));

    assertThat(result.userId().version()).isEqualTo(7);
  }
}
