package com.banban.ddeulgak.auth.application.domain;

public class UserNotRegisteredException extends RuntimeException {

  public UserNotRegisteredException(SocialProvider provider) {
    super("No user registered with this " + provider + " account");
  }
}
