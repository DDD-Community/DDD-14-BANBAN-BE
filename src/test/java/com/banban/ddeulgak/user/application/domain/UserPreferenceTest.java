package com.banban.ddeulgak.user.application.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class UserPreferenceTest {

  private static final UUID USER_ID = UUID.randomUUID();

  @ParameterizedTest
  @ValueSource(strings = {"00:00", "21:00", "23:00"})
  void acceptsNotificationTimeOnTheHour(String time) {
    assertThatCode(() -> preferenceAt(LocalTime.parse(time))).doesNotThrowAnyException();
  }

  @ParameterizedTest
  @ValueSource(strings = {"21:30", "21:00:01", "21:00:00.001"})
  void rejectsNotificationTimeNotOnTheHour(String time) {
    assertThatThrownBy(() -> preferenceAt(LocalTime.parse(time)))
        .isInstanceOf(IllegalArgumentException.class);
  }

  private static UserPreference preferenceAt(LocalTime time) {
    return new UserPreference(
        USER_ID, InterestCategory.DEV_AI, IdeaType.PRACTICAL_TOOL, time, true);
  }

  @Test
  void changeKeepsFieldsThatAreNotGiven() {
    UserPreference changed =
        preferenceAt(LocalTime.of(9, 0)).change(InterestCategory.FOOD, null, null, null);

    assertThat(changed)
        .isEqualTo(
            new UserPreference(
                USER_ID, InterestCategory.FOOD, IdeaType.PRACTICAL_TOOL, LocalTime.of(9, 0), true));
  }
}
