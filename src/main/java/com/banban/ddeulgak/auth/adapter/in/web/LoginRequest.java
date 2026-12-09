package com.banban.ddeulgak.auth.adapter.in.web;

import com.banban.ddeulgak.auth.application.port.in.LoginCommand;
import jakarta.validation.constraints.NotBlank;

record LoginRequest(@NotBlank String provider, @NotBlank String idToken) {

  LoginCommand toCommand() {
    return new LoginCommand(provider, idToken);
  }
}
