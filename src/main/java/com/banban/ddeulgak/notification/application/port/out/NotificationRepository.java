package com.banban.ddeulgak.notification.application.port.out;

import com.banban.ddeulgak.notification.application.domain.Notification;
import java.util.List;
import java.util.UUID;

public interface NotificationRepository {

  boolean save(Notification notification);

  List<Notification> findRecentByUserId(UUID userId);

  long countUnreadByUserId(UUID userId);

  void markRead(UUID userId, UUID id);

  void deleteByUserId(UUID userId);
}
