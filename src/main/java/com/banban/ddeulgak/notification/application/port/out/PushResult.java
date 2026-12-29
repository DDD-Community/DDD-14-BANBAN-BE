package com.banban.ddeulgak.notification.application.port.out;

import java.util.List;

public record PushResult(List<String> unregisteredTokens) {

  public PushResult {
    unregisteredTokens = List.copyOf(unregisteredTokens);
  }
}
