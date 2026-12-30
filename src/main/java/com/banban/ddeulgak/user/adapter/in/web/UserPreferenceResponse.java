package com.banban.ddeulgak.user.adapter.in.web;

import com.banban.ddeulgak.user.application.port.in.UserPreferenceResult;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalTime;

record UserPreferenceResponse(
    @Schema(description = "알림 시간 (24시간 HH:mm)", type = "string", example = "21:00")
        @JsonFormat(pattern = "HH:mm")
        LocalTime notificationTime,
    @Schema(description = "새 아이디어 알림 여부", example = "true") boolean pushEnabled,
    @Schema(description = "답글 알림 여부", example = "true") boolean replyPushEnabled) {

  static UserPreferenceResponse from(UserPreferenceResult result) {
    return new UserPreferenceResponse(
        result.notificationTime(), result.pushEnabled(), result.replyPushEnabled());
  }
}
