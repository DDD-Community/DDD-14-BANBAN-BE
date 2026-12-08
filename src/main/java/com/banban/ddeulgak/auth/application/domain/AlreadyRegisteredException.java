package com.banban.ddeulgak.auth.application.domain;

public class AlreadyRegisteredException extends RuntimeException {

  public AlreadyRegisteredException(SocialProvider provider) {
    super("A user is already registered with this " + provider + " account");
  }
}
