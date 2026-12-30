package com.banban.ddeulgak.notification.application.domain;

import java.util.Objects;
import java.util.UUID;

public record DeviceToken(UUID userId, String token, DevicePlatform platform) {

  public DeviceToken {
    Objects.requireNonNull(userId);
    Objects.requireNonNull(platform);
    if (token == null || token.isBlank()) {
      throw new IllegalArgumentException("token must not be blank");
    }
  }
}
