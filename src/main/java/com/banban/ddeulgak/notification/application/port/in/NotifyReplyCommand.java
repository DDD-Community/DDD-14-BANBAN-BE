package com.banban.ddeulgak.notification.application.port.in;

import java.time.LocalDate;
import java.util.UUID;

public record NotifyReplyCommand(
    UUID recipientId,
    UUID authorId,
    LocalDate ideaDate,
    int categoryId,
    int rank,
    UUID commentId,
    String body) {}
