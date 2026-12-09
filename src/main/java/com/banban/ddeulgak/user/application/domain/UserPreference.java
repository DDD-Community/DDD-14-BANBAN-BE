package com.banban.ddeulgak.user.application.domain;

import java.time.LocalTime;
import java.util.Objects;
import java.util.UUID;

public record UserPreference(
    UUID userId,
    InterestCategory interestCategory,
    IdeaType ideaType,
    LocalTime notificationTime,
    boolean pushEnabled) {

  public UserPreference {
    Objects.requireNonNull(userId);
    Objects.requireNonNull(interestCategory);
    Objects.requireNonNull(ideaType);
    Objects.requireNonNull(notificationTime);
    if (!notificationTime.equals(notificationTime.withMinute(0).withSecond(0).withNano(0))) {
      throw new IllegalArgumentException("notificationTime must be on the hour");
    }
  }

  public static UserPreference initial(
      UUID userId,
      InterestCategory interestCategory,
      IdeaType ideaType,
      LocalTime notificationTime) {
    return new UserPreference(userId, interestCategory, ideaType, notificationTime, true);
  }

  public UserPreference change(
      InterestCategory interestCategory,
      IdeaType ideaType,
      LocalTime notificationTime,
      Boolean pushEnabled) {
    return new UserPreference(
        userId,
        interestCategory != null ? interestCategory : this.interestCategory,
        ideaType != null ? ideaType : this.ideaType,
        notificationTime != null ? notificationTime : this.notificationTime,
        pushEnabled != null ? pushEnabled : this.pushEnabled);
  }
}
