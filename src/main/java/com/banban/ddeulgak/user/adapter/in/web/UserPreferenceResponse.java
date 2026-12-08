package com.banban.ddeulgak.user.adapter.in.web;

import com.banban.ddeulgak.user.application.port.in.UserPreferenceResult;
import java.time.LocalTime;

record UserPreferenceResponse(
    String interestCategory, String ideaType, LocalTime notificationTime) {

  static UserPreferenceResponse from(UserPreferenceResult result) {
    return new UserPreferenceResponse(
        result.interestCategory(), result.ideaType(), result.notificationTime());
  }
}
