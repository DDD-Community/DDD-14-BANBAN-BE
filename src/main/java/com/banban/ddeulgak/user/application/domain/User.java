package com.banban.ddeulgak.user.application.domain;

public record User(Long id) {

  public static User create() {
    return new User(null);
  }
}
