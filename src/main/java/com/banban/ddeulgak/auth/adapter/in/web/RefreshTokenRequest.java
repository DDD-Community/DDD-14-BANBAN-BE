package com.banban.ddeulgak.auth.adapter.in.web;

import com.banban.ddeulgak.auth.application.port.in.RefreshTokenCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

record RefreshTokenRequest(
    @Schema(description = "refresh token", example = "q8Zf0m3Xx7d2TQ1nH5bW4uYk9pLrC6sAeVgJiO0tN2E")
        @NotBlank
        String refreshToken) {

  RefreshTokenCommand toCommand() {
    return new RefreshTokenCommand(refreshToken);
  }
}
