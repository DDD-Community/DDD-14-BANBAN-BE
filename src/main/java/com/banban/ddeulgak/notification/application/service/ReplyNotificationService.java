package com.banban.ddeulgak.notification.application.service;

import com.banban.ddeulgak.notification.application.domain.Notification;
import com.banban.ddeulgak.notification.application.port.in.NotifyReplyCommand;
import com.banban.ddeulgak.notification.application.port.in.NotifyReplyUseCase;
import com.banban.ddeulgak.notification.application.port.out.NotificationRepository;
import com.banban.ddeulgak.user.application.port.in.GetUserPreferenceUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;

@Service
@RequiredArgsConstructor
class ReplyNotificationService implements NotifyReplyUseCase {

  private static final int PUSH_BODY_LENGTH = 100;

  private final GetUserPreferenceUseCase getUserPreferenceUseCase;
  private final NotificationRepository notificationRepository;
  private final ApplicationEventPublisher eventPublisher;
  private final PushDelivery pushDelivery;

  @Override
  @Transactional
  public void notify(NotifyReplyCommand command) {
    if (command.recipientId().equals(command.authorId())
        || !getUserPreferenceUseCase.get(command.recipientId()).replyPushEnabled()) {
      return;
    }
    Notification notification =
        Notification.reply(
            command.recipientId(),
            command.ideaDate(),
            command.categoryId(),
            command.rank(),
            command.commentId(),
            command.body());
    notificationRepository.save(notification);
    eventPublisher.publishEvent(notification);
  }

  @TransactionalEventListener
  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public void push(Notification notification) {
    String body = notification.body();
    pushDelivery.deliver(
        notification.userId(),
        notification.toPushMessage(
            body.length() > PUSH_BODY_LENGTH ? body.substring(0, PUSH_BODY_LENGTH) : body));
  }
}
