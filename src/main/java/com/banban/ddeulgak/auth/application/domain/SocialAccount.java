package com.banban.ddeulgak.auth.application.domain;

import java.util.Objects;

public record SocialAccount(Long userId, SocialProvider provider, String providerUserId) {

  public SocialAccount {
    Objects.requireNonNull(userId);
    Objects.requireNonNull(provider);
    Objects.requireNonNull(providerUserId);
  }
}
