package com.banban.ddeulgak.notification.application.service;

import com.banban.ddeulgak.notification.application.domain.NewIdeas;
import com.banban.ddeulgak.notification.application.domain.Notification;
import com.banban.ddeulgak.notification.application.port.in.SendNewIdeasNotificationsUseCase;
import com.banban.ddeulgak.notification.application.port.out.NotificationRepository;
import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas;
import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas.Card;
import com.banban.ddeulgak.user.application.port.in.GetPushTargetsUseCase;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
class NewIdeasNotificationService implements SendNewIdeasNotificationsUseCase {

  private final GetPushTargetsUseCase getPushTargetsUseCase;
  private final TrendIdeas trendIdeas;
  private final NotificationRepository notificationRepository;
  private final PushDelivery pushDelivery;

  @Override
  public void send(LocalDate date, LocalTime notificationTime) {
    Optional<NewIdeas> ideas =
        NewIdeas.of(
            date,
            trendIdeas.find(date).stream()
                .flatMap(snapshot -> snapshot.cards().stream())
                .map(NewIdeasNotificationService::name)
                .toList());
    if (ideas.isEmpty()) {
      return;
    }
    for (UUID userId : getPushTargetsUseCase.getUserIds(date, notificationTime)) {
      try {
        sendTo(userId, ideas.get());
      } catch (RuntimeException e) {
        log.error("New ideas notification failed for user {} ({})", userId, e.getMessage());
      }
    }
  }

  private void sendTo(UUID userId, NewIdeas ideas) {
    Notification notification = Notification.dailyIdea(userId, ideas);
    if (!notificationRepository.save(notification)) {
      return;
    }
    pushDelivery.deliver(userId, notification.toPushMessage(ideas.pushBody()));
  }

  private static String name(Card card) {
    if (card.cardNews() != null
        && card.cardNews().idea() != null
        && card.cardNews().idea().idea_name() != null
        && !card.cardNews().idea().idea_name().isBlank()) {
      return card.cardNews().idea().idea_name();
    }
    return card.keyword();
  }
}
