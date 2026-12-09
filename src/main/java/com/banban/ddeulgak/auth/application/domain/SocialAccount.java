package com.banban.ddeulgak.auth.application.domain;

import java.util.Objects;
import java.util.UUID;

public record SocialAccount(UUID userId, SocialProvider provider, String providerUserId) {

  public SocialAccount {
    Objects.requireNonNull(userId);
    Objects.requireNonNull(provider);
    Objects.requireNonNull(providerUserId);
  }
}
