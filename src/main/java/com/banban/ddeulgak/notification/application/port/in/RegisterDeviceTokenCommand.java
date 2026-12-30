package com.banban.ddeulgak.notification.application.port.in;

import java.util.UUID;

public record RegisterDeviceTokenCommand(UUID userId, String token, String platform) {}
