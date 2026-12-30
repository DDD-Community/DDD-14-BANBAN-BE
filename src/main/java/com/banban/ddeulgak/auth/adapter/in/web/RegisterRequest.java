package com.banban.ddeulgak.auth.adapter.in.web;

import com.banban.ddeulgak.auth.application.port.in.RegisterCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

record RegisterRequest(
    @Schema(
            description = "소셜 로그인 제공자",
            allowableValues = {"KAKAO", "APPLE"},
            example = "KAKAO")
        @NotBlank
        String provider,
    @Schema(
            description = "login에 보냈던 id_token",
            example = "eyJraWQiOiI5ZjI1MmRhZGQ1ZjIzM2Y5M2QyZmE1MjhkMTJmZWEiLCJhbGciOiJSUzI1NiJ9...")
        @NotBlank
        String idToken,
    @Schema(description = "푸시 알림 허용 여부 (OS 알림 권한 결과). 생략하면 false", example = "true")
        Boolean pushEnabled) {
  RegisterCommand toCommand() {
    return new RegisterCommand(provider, idToken, Boolean.TRUE.equals(pushEnabled));
  }
}
