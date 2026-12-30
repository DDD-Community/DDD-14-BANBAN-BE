package com.banban.ddeulgak.auth.application.port.out;

public interface AppleTokenRevoker {

  void revoke(String authorizationCode, String providerUserId);
}
