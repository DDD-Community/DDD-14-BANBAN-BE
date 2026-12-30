package com.banban.ddeulgak.user.application.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class UserPreferenceTest {

  private static final UUID USER_ID = UUID.randomUUID();
  private static final LocalDate TODAY = LocalDate.of(2026, 12, 30);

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
    return new UserPreference(USER_ID, time, true, true, null, null);
  }

  @Test
  void changeKeepsFieldsThatAreNotGiven() {
    UserPreference changed = preferenceAt(LocalTime.of(9, 0)).change(null, false, null, TODAY);

    assertThat(changed)
        .isEqualTo(new UserPreference(USER_ID, LocalTime.of(9, 0), false, true, null, null));
  }

  @Test
  void changedNotificationTimeAppliesFromTheNextDay() {
    UserPreference changed =
        preferenceAt(LocalTime.of(8, 0)).change(LocalTime.of(19, 0), null, null, TODAY);

    assertThat(changed.notificationTime()).isEqualTo(LocalTime.of(19, 0));
    assertThat(changed.notificationTimeOn(TODAY)).isEqualTo(LocalTime.of(8, 0));
    assertThat(changed.notificationTimeOn(TODAY.plusDays(1))).isEqualTo(LocalTime.of(19, 0));
  }

  @Test
  void changingTwiceOnTheSameDayKeepsTodaysOriginalTime() {
    UserPreference changed =
        preferenceAt(LocalTime.of(8, 0))
            .change(LocalTime.of(19, 0), null, null, TODAY)
            .change(LocalTime.of(21, 0), null, null, TODAY);

    assertThat(changed.notificationTimeOn(TODAY)).isEqualTo(LocalTime.of(8, 0));
    assertThat(changed.notificationTimeOn(TODAY.plusDays(1))).isEqualTo(LocalTime.of(21, 0));
  }
}
