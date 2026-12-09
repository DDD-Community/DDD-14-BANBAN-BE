package com.banban.ddeulgak.auth.adapter.in.web;

import com.banban.ddeulgak.auth.application.port.in.AuthTokenResult;
import io.swagger.v3.oas.annotations.media.Schema;

record TokenResponse(
    @Schema(
            description = "access token (30분)",
            example = "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIxIiwiaXNzIjoiZGRldWxnYWsifQ.signature")
        String accessToken,
    @Schema(
            description = "refresh token (14일, 1회용)",
            example = "q8Zf0m3Xx7d2TQ1nH5bW4uYk9pLrC6sAeVgJiO0tN2E")
        String refreshToken) {

  static TokenResponse from(AuthTokenResult result) {
    return new TokenResponse(result.accessToken(), result.refreshToken());
  }
}
