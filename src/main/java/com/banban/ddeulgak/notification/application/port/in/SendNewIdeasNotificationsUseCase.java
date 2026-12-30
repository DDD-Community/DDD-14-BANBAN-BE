package com.banban.ddeulgak.notification.application.port.in;

import java.time.LocalDate;
import java.time.LocalTime;

public interface SendNewIdeasNotificationsUseCase {

  void send(LocalDate date, LocalTime notificationTime);
}
