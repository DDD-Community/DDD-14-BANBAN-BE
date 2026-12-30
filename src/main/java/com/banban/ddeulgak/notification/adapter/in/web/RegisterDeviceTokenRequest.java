package com.banban.ddeulgak.notification.adapter.in.web;

import com.banban.ddeulgak.notification.application.port.in.RegisterDeviceTokenCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.UUID;

record RegisterDeviceTokenRequest(
    @Schema(description = "FCM 등록 토큰", example = "fGq3x9Zk...:APA91bH...")
        @NotBlank
        @Size(max = 4096)
        String token,
    @Schema(
            description = "기기 플랫폼",
            allowableValues = {"IOS", "ANDROID"},
            example = "IOS")
        @NotBlank
        String platform) {

  RegisterDeviceTokenCommand toCommand(UUID userId) {
    return new RegisterDeviceTokenCommand(userId, token, platform);
  }
}
