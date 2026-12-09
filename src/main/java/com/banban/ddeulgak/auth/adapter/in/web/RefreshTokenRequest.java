package com.banban.ddeulgak.auth.adapter.in.web;

import com.banban.ddeulgak.auth.application.port.in.RefreshTokenCommand;
import jakarta.validation.constraints.NotBlank;

record RefreshTokenRequest(@NotBlank String refreshToken) {

  RefreshTokenCommand toCommand() {
    return new RefreshTokenCommand(refreshToken);
  }
}
