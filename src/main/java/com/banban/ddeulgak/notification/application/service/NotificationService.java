package com.banban.ddeulgak.notification.application.service;

import com.banban.ddeulgak.notification.application.domain.Notification;
import com.banban.ddeulgak.notification.application.port.in.GetNotificationsUseCase;
import com.banban.ddeulgak.notification.application.port.in.NotificationResult;
import com.banban.ddeulgak.notification.application.port.in.ReadNotificationCommand;
import com.banban.ddeulgak.notification.application.port.in.ReadNotificationUseCase;
import com.banban.ddeulgak.notification.application.port.out.NotificationRepository;
import com.banban.ddeulgak.user.application.port.in.UserWithdrawn;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class NotificationService implements GetNotificationsUseCase, ReadNotificationUseCase {

  private final NotificationRepository notificationRepository;

  @Override
  @Transactional(readOnly = true)
  public List<NotificationResult> get(UUID userId) {
    return notificationRepository.findRecentByUserId(userId).stream()
        .map(NotificationService::toResult)
        .toList();
  }

  @Override
  @Transactional(readOnly = true)
  public long countUnread(UUID userId) {
    return notificationRepository.countUnreadByUserId(userId);
  }

  @Override
  @Transactional
  public void read(ReadNotificationCommand command) {
    notificationRepository.markRead(command.userId(), command.notificationId());
  }

  private static NotificationResult toResult(Notification notification) {
    return new NotificationResult(
        notification.id(),
        notification.type().name(),
        notification.type().title(),
        notification.body(),
        notification.ideaDate(),
        notification.categoryId(),
        notification.rank(),
        notification.commentId(),
        notification.readAt() != null,
        notification.createdAt());
  }

  @EventListener
  public void on(UserWithdrawn event) {
    notificationRepository.deleteByUserId(event.userId());
  }
}
