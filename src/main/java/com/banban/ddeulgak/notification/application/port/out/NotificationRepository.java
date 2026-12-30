package com.banban.ddeulgak.notification.application.port.out;

import com.banban.ddeulgak.notification.application.domain.Notification;

public interface NotificationRepository {

  boolean save(Notification notification);
}
