package com.banban.ddeulgak.notification.application.port.in;

import java.util.List;
import java.util.UUID;

public interface GetNotificationsUseCase {

  List<NotificationResult> get(UUID userId);

  long countUnread(UUID userId);
}
