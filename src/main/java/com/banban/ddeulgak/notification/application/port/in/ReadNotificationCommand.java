package com.banban.ddeulgak.notification.application.port.in;

import java.util.UUID;

public record ReadNotificationCommand(UUID userId, UUID notificationId) {}
