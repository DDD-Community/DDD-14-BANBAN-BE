package com.banban.ddeulgak.notification.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.banban.ddeulgak.IntegrationTest;
import com.banban.ddeulgak.notification.application.domain.PushMessage;
import com.banban.ddeulgak.notification.application.port.in.GetNotificationsUseCase;
import com.banban.ddeulgak.notification.application.port.in.NotifyReplyCommand;
import com.banban.ddeulgak.notification.application.port.in.NotifyReplyUseCase;
import com.banban.ddeulgak.notification.application.port.in.RegisterDeviceTokenCommand;
import com.banban.ddeulgak.notification.application.port.in.RegisterDeviceTokenUseCase;
import com.banban.ddeulgak.notification.application.port.out.PushResult;
import com.banban.ddeulgak.notification.application.port.out.PushSender;
import com.banban.ddeulgak.user.application.port.in.RegisterUserCommand;
import com.banban.ddeulgak.user.application.port.in.RegisterUserUseCase;
import com.banban.ddeulgak.user.application.port.in.UpdateUserPreferenceCommand;
import com.banban.ddeulgak.user.application.port.in.UpdateUserPreferenceUseCase;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@IntegrationTest
class ReplyNotificationServiceTest {

  static final LocalDate IDEA_DATE = LocalDate.of(2026, 12, 29);

  @Autowired NotifyReplyUseCase notifyReplyUseCase;
  @Autowired GetNotificationsUseCase getNotificationsUseCase;
  @Autowired RegisterUserUseCase registerUserUseCase;
  @Autowired UpdateUserPreferenceUseCase updateUserPreferenceUseCase;
  @Autowired RegisterDeviceTokenUseCase registerDeviceTokenUseCase;
  @MockitoBean PushSender pushSender;

  UUID recipientId;
  UUID authorId;
  UUID commentId;
  String token;

  @BeforeEach
  void setUp() {
    recipientId = newUserId();
    authorId = newUserId();
    commentId = UUID.randomUUID();
    token = "fcm-" + UUID.randomUUID();
    registerDeviceTokenUseCase.register(new RegisterDeviceTokenCommand(recipientId, token, "IOS"));
    when(pushSender.send(any(), any())).thenReturn(new PushResult(List.of()));
  }

  @Test
  void pushesTheReplyAndKeepsItInTheInbox() {
    notifyReplyUseCase.notify(reply(authorId, "저도요. 층별로 보이면 더 좋겠어요"));

    ArgumentCaptor<PushMessage> message = ArgumentCaptor.forClass(PushMessage.class);
    verify(pushSender).send(eq(List.of(token)), message.capture());
    assertThat(message.getValue().title()).isEqualTo("내 댓글에 답글이 달렸어요");
    assertThat(message.getValue().body()).isEqualTo("저도요. 층별로 보이면 더 좋겠어요");
    assertThat(message.getValue().data())
        .containsEntry("type", "REPLY")
        .containsEntry("date", "2026-12-29")
        .containsEntry("categoryId", "18")
        .containsEntry("rank", "1")
        .containsEntry("commentId", commentId.toString());
    assertThat(getNotificationsUseCase.get(recipientId))
        .singleElement()
        .satisfies(notification -> {
          assertThat(notification.type()).isEqualTo("REPLY");
          assertThat(notification.body()).isEqualTo("저도요. 층별로 보이면 더 좋겠어요");
          assertThat(notification.commentId()).isEqualTo(commentId);
        });
  }

  @Test
  void shortensLongRepliesInThePush() {
    notifyReplyUseCase.notify(reply(authorId, "가".repeat(300)));

    ArgumentCaptor<PushMessage> message = ArgumentCaptor.forClass(PushMessage.class);
    verify(pushSender).send(any(), message.capture());
    assertThat(message.getValue().body()).hasSize(100);
  }

  @Test
  void skipsRecipientsWhoTurnedReplyNotificationsOff() {
    updateUserPreferenceUseCase.update(
        new UpdateUserPreferenceCommand(recipientId, null, null, false));

    notifyReplyUseCase.notify(reply(authorId, "답글"));

    verify(pushSender, never()).send(any(), any());
    assertThat(getNotificationsUseCase.get(recipientId)).isEmpty();
  }

  @Test
  void skipsRepliesToOwnComment() {
    notifyReplyUseCase.notify(reply(recipientId, "답글"));

    verify(pushSender, never()).send(any(), any());
    assertThat(getNotificationsUseCase.get(recipientId)).isEmpty();
  }

  private NotifyReplyCommand reply(UUID author, String body) {
    return new NotifyReplyCommand(recipientId, author, IDEA_DATE, 18, 1, commentId, body);
  }

  private UUID newUserId() {
    return registerUserUseCase.register(new RegisterUserCommand(true)).userId();
  }
}
