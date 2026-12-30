package com.banban.ddeulgak.notification.application.domain;

import java.util.Map;

public record PushMessage(String title, String body, Map<String, String> data) {

  public PushMessage {
    if (title == null || title.isBlank()) {
      throw new IllegalArgumentException("title must not be blank");
    }
    if (body == null || body.isBlank()) {
      throw new IllegalArgumentException("body must not be blank");
    }
    data = data == null ? Map.of() : Map.copyOf(data);
  }
}
