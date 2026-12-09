package com.banban.ddeulgak.user.adapter.in.web;

import com.banban.ddeulgak.user.application.port.in.UpdateUserPreferenceCommand;
import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalTime;
import java.util.UUID;

record UpdateUserPreferenceRequest(
    String interestCategory,
    String ideaType,
    @JsonFormat(pattern = "HH:mm") LocalTime notificationTime,
    Boolean pushEnabled) {

  UpdateUserPreferenceCommand toCommand(UUID userId) {
    return new UpdateUserPreferenceCommand(
        userId, interestCategory, ideaType, notificationTime, pushEnabled);
  }
}
