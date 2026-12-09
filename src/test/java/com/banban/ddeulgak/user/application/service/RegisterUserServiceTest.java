package com.banban.ddeulgak.user.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.banban.ddeulgak.IntegrationTest;
import com.banban.ddeulgak.user.application.domain.IdeaType;
import com.banban.ddeulgak.user.application.domain.InterestCategory;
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
  void registersUserWithPreference() {
    var result =
        registerUserUseCase.register(
            new RegisterUserCommand("FOOD", "MEME_TREND", LocalTime.of(21, 0), false));

    assertThat(userPreferenceRepository.findByUserId(result.userId()))
        .contains(
            new UserPreference(
                result.userId(),
                InterestCategory.FOOD,
                IdeaType.MEME_TREND,
                LocalTime.of(21, 0),
                false));
  }

  @Test
  void issuesTimeOrderedUserId() {
    var result =
        registerUserUseCase.register(
            new RegisterUserCommand("FOOD", "MEME_TREND", LocalTime.of(21, 0), false));

    assertThat(result.userId().version()).isEqualTo(7);
  }
}
