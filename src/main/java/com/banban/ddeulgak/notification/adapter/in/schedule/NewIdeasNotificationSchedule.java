package com.banban.ddeulgak.notification.adapter.in.schedule;

import com.banban.ddeulgak.notification.application.port.in.SendNewIdeasNotificationsUseCase;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@EnableScheduling
@RequiredArgsConstructor
@ConditionalOnProperty(name = "notifications.enabled", havingValue = "true")
class NewIdeasNotificationSchedule {

  private static final String SEOUL = "Asia/Seoul";

  private final SendNewIdeasNotificationsUseCase sendNewIdeasNotificationsUseCase;

  @Scheduled(cron = "0 0 * * * *", zone = SEOUL)
  void send() {
    LocalDateTime now = LocalDateTime.now(ZoneId.of(SEOUL)).truncatedTo(ChronoUnit.HOURS);
    sendNewIdeasNotificationsUseCase.send(now.toLocalDate(), now.toLocalTime());
  }
}
