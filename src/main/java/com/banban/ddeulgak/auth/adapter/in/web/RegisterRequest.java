package com.banban.ddeulgak.auth.adapter.in.web;

import com.banban.ddeulgak.auth.application.port.in.RegisterCommand;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalTime;

record RegisterRequest(
    @NotBlank String provider,
    @NotBlank String idToken,
    @NotBlank String interestCategory,
    @NotBlank String ideaType,
    @NotNull @JsonFormat(pattern = "HH:mm") LocalTime notificationTime) {

  RegisterCommand toCommand() {
    return new RegisterCommand(provider, idToken, interestCategory, ideaType, notificationTime);
  }
}
