package com.banban.ddeulgak.notification.application.port.in;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record NotificationResult(
    UUID id,
    String type,
    String title,
    String body,
    LocalDate date,
    Integer categoryId,
    Integer rank,
    UUID commentId,
    boolean read,
    Instant createdAt) {}
