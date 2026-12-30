package com.banban.ddeulgak.notification.application.service;

import com.banban.ddeulgak.notification.application.domain.NewIdeasMessage;
import com.banban.ddeulgak.notification.application.domain.PushMessage;
import com.banban.ddeulgak.notification.application.port.in.SendNewIdeasNotificationsUseCase;
import com.banban.ddeulgak.notification.application.port.out.DeviceTokenRepository;
import com.banban.ddeulgak.notification.application.port.out.PushResult;
import com.banban.ddeulgak.notification.application.port.out.PushSender;
import com.banban.ddeulgak.notification.application.port.out.SentNotificationRepository;
import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas;
import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas.Card;
import com.banban.ddeulgak.user.application.port.in.GetPushTargetsUseCase;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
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
  private final DeviceTokenRepository deviceTokenRepository;
  private final SentNotificationRepository sentNotificationRepository;
  private final PushSender pushSender;

  @Override
  public void send(LocalDate date, LocalTime notificationTime) {
    Optional<PushMessage> message =
        NewIdeasMessage.of(
            date,
            trendIdeas.find(date).stream()
                .flatMap(ideas -> ideas.cards().stream())
                .map(NewIdeasNotificationService::name)
                .toList());
    if (message.isEmpty()) {
      return;
    }
    for (UUID userId : getPushTargetsUseCase.getUserIds(date, notificationTime)) {
      try {
        sendTo(userId, date, message.get());
      } catch (RuntimeException e) {
        log.error("New ideas notification failed for user {} ({})", userId, e.getMessage());
      }
    }
  }

  private void sendTo(UUID userId, LocalDate date, PushMessage message) {
    List<String> tokens = deviceTokenRepository.findTokensByUserId(userId);
    if (tokens.isEmpty() || !sentNotificationRepository.claim(userId, date)) {
      return;
    }
    PushResult result = pushSender.send(tokens, message);
    if (!result.unregisteredTokens().isEmpty()) {
      deviceTokenRepository.deleteByTokens(result.unregisteredTokens());
    }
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
