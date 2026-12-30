package com.banban.ddeulgak.notification.application.domain;

import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

public record Notification(
    UUID id,
    UUID userId,
    NotificationType type,
    String body,
    LocalDate ideaDate,
    Integer categoryId,
    Integer rank,
    UUID commentId,
    Instant readAt,
    Instant createdAt) {

  public static Notification dailyIdea(UUID userId, NewIdeas ideas) {
    return new Notification(
        UUID.randomUUID(),
        userId,
        NotificationType.DAILY_IDEA,
        ideas.summary(),
        ideas.date(),
        null,
        null,
        null,
        null,
        Instant.now());
  }

  public PushMessage toPushMessage(String pushBody) {
    Map<String, String> data = new LinkedHashMap<>();
    data.put("type", type.name());
    data.put("notificationId", id.toString());
    data.put("date", ideaDate.toString());
    return new PushMessage(type.title(), pushBody, data);
  }
}
