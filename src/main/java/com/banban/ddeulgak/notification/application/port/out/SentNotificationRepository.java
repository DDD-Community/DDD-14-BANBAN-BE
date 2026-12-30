package com.banban.ddeulgak.notification.application.port.out;

import java.time.LocalDate;
import java.util.UUID;

public interface SentNotificationRepository {

  boolean claim(UUID userId, LocalDate ideaDate);
}
