package com.banban.ddeulgak.user.application.port.in;

import java.time.LocalTime;

public record UserPreferenceResult(
    LocalTime notificationTime, boolean pushEnabled, boolean replyPushEnabled) {}
