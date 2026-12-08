package com.banban.ddeulgak.auth.adapter.in.web;

import com.banban.ddeulgak.auth.application.port.in.LogoutCommand;
import jakarta.validation.constraints.NotBlank;

record LogoutRequest(@NotBlank String refreshToken) {

  LogoutCommand toCommand() {
    return new LogoutCommand(refreshToken);
  }
}
