package com.banban.ddeulgak.user.application.domain;

import java.time.LocalTime;
import java.util.Objects;
import java.util.UUID;

public record UserPreference(UUID userId, LocalTime notificationTime, boolean pushEnabled) {
  private static final LocalTime DEFAULT_NOTIFICATION_TIME = LocalTime.of(8, 0);

  public UserPreference {
    Objects.requireNonNull(userId);
    Objects.requireNonNull(notificationTime);
    if (!notificationTime.equals(notificationTime.withMinute(0).withSecond(0).withNano(0))) {
      throw new IllegalArgumentException("notificationTime must be on the hour");
    }
  }

  public static UserPreference initial(UUID userId, boolean pushEnabled) {
    return new UserPreference(userId, DEFAULT_NOTIFICATION_TIME, pushEnabled);
  }

  public UserPreference change(LocalTime notificationTime, Boolean pushEnabled) {
    return new UserPreference(
        userId,
        notificationTime != null ? notificationTime : this.notificationTime,
        pushEnabled != null ? pushEnabled : this.pushEnabled);
  }
}
