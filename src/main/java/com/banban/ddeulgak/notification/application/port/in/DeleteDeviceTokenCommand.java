package com.banban.ddeulgak.notification.application.port.in;

import java.util.UUID;

public record DeleteDeviceTokenCommand(UUID userId, String token) {}
