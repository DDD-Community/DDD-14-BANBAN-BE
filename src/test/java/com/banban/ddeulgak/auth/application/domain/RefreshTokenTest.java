package com.banban.ddeulgak.auth.application.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RefreshTokenTest {

  static final Instant EXPIRES_AT = Instant.parse("2026-12-23T00:00:00Z");

  @Test
  void hashIsSha256Hex() {
    assertThat(RefreshToken.hash("token"))
        .isEqualTo("3c469e9d6c5875d37a43f353d4f88e61fcf812c66eee3457465a40b0da4153e0");
  }

  @Test
  void isNotExpiredBeforeExpiresAt() {
    assertThat(token().isExpiredAt(EXPIRES_AT.minusSeconds(1))).isFalse();
  }

  @Test
  void isExpiredAtExpiresAt() {
    assertThat(token().isExpiredAt(EXPIRES_AT)).isTrue();
  }

  private static RefreshToken token() {
    return new RefreshToken(UUID.randomUUID(), "hash", EXPIRES_AT);
  }
}
