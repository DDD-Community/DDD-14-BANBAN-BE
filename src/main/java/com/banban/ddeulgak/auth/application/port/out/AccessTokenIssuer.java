package com.banban.ddeulgak.auth.application.port.out;

public interface AccessTokenIssuer {

  String issue(Long userId);
}
