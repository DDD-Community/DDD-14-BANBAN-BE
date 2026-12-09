package com.banban.ddeulgak.user.application.domain;

import java.util.UUID;

public record User(UUID id) {

  public static User create() {
    return new User(null);
  }
}
