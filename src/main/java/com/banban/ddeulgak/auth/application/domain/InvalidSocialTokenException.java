package com.banban.ddeulgak.auth.application.domain;

public class InvalidSocialTokenException extends RuntimeException {

  public InvalidSocialTokenException(SocialProvider provider, Throwable cause) {
    super("Invalid " + provider + " id_token", cause);
  }
}
