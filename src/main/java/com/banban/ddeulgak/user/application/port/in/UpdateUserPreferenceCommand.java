package com.banban.ddeulgak.user.application.port.in;

import java.time.LocalTime;
import java.util.UUID;

public record UpdateUserPreferenceCommand(
    UUID userId, LocalTime notificationTime, Boolean pushEnabled, Boolean replyPushEnabled) {}
