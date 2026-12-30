package com.banban.ddeulgak.user.application.domain;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Objects;
import java.util.UUID;

public record UserPreference(
    UUID userId,
    LocalTime notificationTime,
    boolean pushEnabled,
    boolean replyPushEnabled,
    LocalTime previousNotificationTime,
    LocalDate notificationTimeChangedOn) {
  private static final LocalTime DEFAULT_NOTIFICATION_TIME = LocalTime.of(8, 0);

  public UserPreference {
    Objects.requireNonNull(userId);
    Objects.requireNonNull(notificationTime);
    if (!notificationTime.equals(notificationTime.withMinute(0).withSecond(0).withNano(0))) {
      throw new IllegalArgumentException("notificationTime must be on the hour");
    }
  }

  public static UserPreference initial(UUID userId, boolean pushEnabled) {
    return new UserPreference(userId, DEFAULT_NOTIFICATION_TIME, pushEnabled, true, null, null);
  }

  public UserPreference change(
      LocalTime notificationTime, Boolean pushEnabled, Boolean replyPushEnabled, LocalDate today) {
    boolean enabled = pushEnabled != null ? pushEnabled : this.pushEnabled;
    boolean replyEnabled = replyPushEnabled != null ? replyPushEnabled : this.replyPushEnabled;
    if (notificationTime == null || notificationTime.equals(this.notificationTime)) {
      return new UserPreference(
          userId,
          this.notificationTime,
          enabled,
          replyEnabled,
          previousNotificationTime,
          notificationTimeChangedOn);
    }
    return new UserPreference(
        userId, notificationTime, enabled, replyEnabled, notificationTimeOn(today), today);
  }

  public LocalTime notificationTimeOn(LocalDate date) {
    return date.equals(notificationTimeChangedOn) ? previousNotificationTime : notificationTime;
  }
}
