package com.banban.ddeulgak.user.application.port.in;

import java.time.LocalTime;

public record UserPreferenceResult(
    String interestCategory, String ideaType, LocalTime notificationTime, boolean pushEnabled) {}
