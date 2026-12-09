package com.banban.ddeulgak.auth.adapter.in.web;

import com.banban.ddeulgak.auth.application.port.in.AuthTokenResult;

record TokenResponse(String accessToken, String refreshToken) {

  static TokenResponse from(AuthTokenResult result) {
    return new TokenResponse(result.accessToken(), result.refreshToken());
  }
}
