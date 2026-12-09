package com.banban.ddeulgak.auth.application.port.in;

import java.time.LocalTime;

public record RegisterCommand(
    String provider,
    String idToken,
    String interestCategory,
    String ideaType,
    LocalTime notificationTime,
    boolean pushEnabled) {}
