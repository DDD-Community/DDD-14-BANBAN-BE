package com.banban.ddeulgak.auth.application.port.out;

import java.util.UUID;

public interface AccessTokenIssuer {

  String issue(UUID userId);
}
