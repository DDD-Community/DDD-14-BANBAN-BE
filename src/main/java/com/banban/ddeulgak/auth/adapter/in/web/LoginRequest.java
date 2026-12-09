package com.banban.ddeulgak.auth.adapter.in.web;

import com.banban.ddeulgak.auth.application.port.in.LoginCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

record LoginRequest(
    @Schema(
            description = "소셜 로그인 제공자",
            allowableValues = {"KAKAO", "APPLE"},
            example = "KAKAO")
        @NotBlank
        String provider,
    @Schema(
            description = "카카오·Apple SDK의 id_token",
            example = "eyJraWQiOiI5ZjI1MmRhZGQ1ZjIzM2Y5M2QyZmE1MjhkMTJmZWEiLCJhbGciOiJSUzI1NiJ9...")
        @NotBlank
        String idToken) {

  LoginCommand toCommand() {
    return new LoginCommand(provider, idToken);
  }
}
