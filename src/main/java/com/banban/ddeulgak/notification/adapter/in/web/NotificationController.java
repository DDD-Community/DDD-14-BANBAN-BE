package com.banban.ddeulgak.notification.adapter.in.web;

import com.banban.ddeulgak.notification.application.port.in.GetNotificationsUseCase;
import com.banban.ddeulgak.notification.application.port.in.ReadNotificationCommand;
import com.banban.ddeulgak.notification.application.port.in.ReadNotificationUseCase;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
class NotificationController implements NotificationApi {

  private final GetNotificationsUseCase getNotificationsUseCase;
  private final ReadNotificationUseCase readNotificationUseCase;

  @GetMapping
  @Override
  public NotificationsResponse list(@AuthenticationPrincipal Jwt jwt) {
    return NotificationsResponse.from(getNotificationsUseCase.get(userId(jwt)));
  }

  @GetMapping("/unread-count")
  @Override
  public UnreadNotificationCountResponse unreadCount(@AuthenticationPrincipal Jwt jwt) {
    return new UnreadNotificationCountResponse(getNotificationsUseCase.countUnread(userId(jwt)));
  }

  @PutMapping("/{notificationId}/read")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @Override
  public void read(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID notificationId) {
    readNotificationUseCase.read(new ReadNotificationCommand(userId(jwt), notificationId));
  }

  private static UUID userId(Jwt jwt) {
    return UUID.fromString(jwt.getSubject());
  }
}
