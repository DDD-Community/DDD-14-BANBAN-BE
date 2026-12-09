package com.banban.ddeulgak.user.application.port.in;

import java.time.LocalTime;

public record RegisterUserCommand(
    String interestCategory, String ideaType, LocalTime notificationTime, boolean pushEnabled) {}
