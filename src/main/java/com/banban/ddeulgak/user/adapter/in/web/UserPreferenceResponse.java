package com.banban.ddeulgak.user.adapter.in.web;

import com.banban.ddeulgak.user.application.port.in.UserPreferenceResult;
import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalTime;

record UserPreferenceResponse(
    String interestCategory,
    String ideaType,
    @JsonFormat(pattern = "HH:mm") LocalTime notificationTime,
    boolean pushEnabled) {

  static UserPreferenceResponse from(UserPreferenceResult result) {
    return new UserPreferenceResponse(
        result.interestCategory(),
        result.ideaType(),
        result.notificationTime(),
        result.pushEnabled());
  }
}
