package com.banban.ddeulgak.user.adapter.in.web;

import com.banban.ddeulgak.user.application.port.in.UpdateUserPreferenceCommand;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalTime;
import java.util.UUID;

record UpdateUserPreferenceRequest(
    @Schema(description = "알림 시간 (24시간 HH:mm, 정각만)", type = "string", example = "09:00")
        @JsonFormat(pattern = "HH:mm")
        LocalTime notificationTime,
    @Schema(description = "새 아이디어 알림 여부", example = "false") Boolean pushEnabled,
    @Schema(description = "답글 알림 여부", example = "false") Boolean replyPushEnabled) {

  UpdateUserPreferenceCommand toCommand(UUID userId) {
    return new UpdateUserPreferenceCommand(userId, notificationTime, pushEnabled, replyPushEnabled);
  }
}
