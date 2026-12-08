package com.banban.ddeulgak.user.adapter.in.web;

import com.banban.ddeulgak.user.application.port.in.UpdateUserPreferenceCommand;
import java.time.LocalTime;
import java.util.UUID;

record UpdateUserPreferenceRequest(
    String interestCategory, String ideaType, LocalTime notificationTime) {

  UpdateUserPreferenceCommand toCommand(UUID userId) {
    return new UpdateUserPreferenceCommand(userId, interestCategory, ideaType, notificationTime);
  }
}
