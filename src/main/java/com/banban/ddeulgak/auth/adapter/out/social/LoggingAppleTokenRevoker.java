package com.banban.ddeulgak.auth.adapter.out.social;

import com.banban.ddeulgak.auth.application.port.out.AppleTokenRevoker;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@ConditionalOnProperty(
    name = "oauth.apple.revoke-enabled",
    havingValue = "false",
    matchIfMissing = true)
class LoggingAppleTokenRevoker implements AppleTokenRevoker {

  @Override
  public void revoke(String authorizationCode, String providerUserId) {
    log.warn("Apple token revocation is disabled; skipped for {}", providerUserId);
  }
}
