package com.banban.ddeulgak.user.application.port.in;

import java.time.LocalTime;
import java.util.UUID;

public record UpdateUserPreferenceCommand(
    UUID userId,
    String interestCategory,
    String ideaType,
    LocalTime notificationTime,
    Boolean pushEnabled) {}
