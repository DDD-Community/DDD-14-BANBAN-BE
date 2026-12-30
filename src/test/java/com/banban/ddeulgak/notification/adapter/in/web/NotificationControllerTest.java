package com.banban.ddeulgak.notification.adapter.in.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.banban.ddeulgak.IntegrationTest;
import com.banban.ddeulgak.auth.application.port.out.AccessTokenIssuer;
import com.banban.ddeulgak.notification.application.domain.NewIdeas;
import com.banban.ddeulgak.notification.application.domain.Notification;
import com.banban.ddeulgak.notification.application.port.out.NotificationRepository;
import com.banban.ddeulgak.user.application.port.in.RegisterUserCommand;
import com.banban.ddeulgak.user.application.port.in.RegisterUserUseCase;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@IntegrationTest
class NotificationControllerTest {

  static final String PATH = "/api/v1/notifications";
  static final LocalDate IDEA_DATE = LocalDate.of(2026, 12, 29);

  @Autowired MockMvc mockMvc;
  @Autowired RegisterUserUseCase registerUserUseCase;
  @Autowired AccessTokenIssuer accessTokenIssuer;
  @Autowired NotificationRepository notificationRepository;

  UUID userId;
  String accessToken;

  @BeforeEach
  void setUp() {
    userId = newUserId();
    accessToken = accessTokenIssuer.issue(userId);
  }

  @Test
  void listsNotificationsNewestFirst() throws Exception {
    UUID commentId = UUID.randomUUID();
    notificationRepository.save(
        Notification.dailyIdea(userId, new NewIdeas(IDEA_DATE, "중고 옷 시세 비교", 4)));
    notificationRepository.save(
        Notification.reply(userId, IDEA_DATE, 18, 1, commentId, "저도요. 층별로 보이면 더 좋겠어요"));

    mockMvc
        .perform(get(PATH).header("Authorization", "Bearer " + accessToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.notifications.length()").value(2))
        .andExpect(jsonPath("$.notifications[0].type").value("REPLY"))
        .andExpect(jsonPath("$.notifications[0].title").value("내 댓글에 답글이 달렸어요"))
        .andExpect(jsonPath("$.notifications[0].body").value("저도요. 층별로 보이면 더 좋겠어요"))
        .andExpect(jsonPath("$.notifications[0].date").value("2026-12-29"))
        .andExpect(jsonPath("$.notifications[0].categoryId").value(18))
        .andExpect(jsonPath("$.notifications[0].rank").value(1))
        .andExpect(jsonPath("$.notifications[0].commentId").value(commentId.toString()))
        .andExpect(jsonPath("$.notifications[0].read").value(false))
        .andExpect(jsonPath("$.notifications[1].type").value("DAILY_IDEA"))
        .andExpect(jsonPath("$.notifications[1].title").value("오늘의 새 아이디어"))
        .andExpect(jsonPath("$.notifications[1].body").value("중고 옷 시세 비교 외 4개"));
  }

  @Test
  void doesNotListNotificationsOfOtherUsers() throws Exception {
    notificationRepository.save(
        Notification.dailyIdea(newUserId(), new NewIdeas(IDEA_DATE, "중고 옷 시세 비교", 4)));

    mockMvc
        .perform(get(PATH).header("Authorization", "Bearer " + accessToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.notifications.length()").value(0));
  }

  @Test
  void readingANotificationLowersUnreadCount() throws Exception {
    Notification notification =
        Notification.dailyIdea(userId, new NewIdeas(IDEA_DATE, "중고 옷 시세 비교", 4));
    notificationRepository.save(notification);
    unreadCount().andExpect(jsonPath("$.count").value(1));

    mockMvc
        .perform(
            put(PATH + "/" + notification.id() + "/read")
                .header("Authorization", "Bearer " + accessToken))
        .andExpect(status().isNoContent());

    unreadCount().andExpect(jsonPath("$.count").value(0));
    mockMvc
        .perform(get(PATH).header("Authorization", "Bearer " + accessToken))
        .andExpect(jsonPath("$.notifications[0].read").value(true));
  }

  @Test
  void cannotReadNotificationOfAnotherUser() throws Exception {
    Notification notification =
        Notification.dailyIdea(userId, new NewIdeas(IDEA_DATE, "중고 옷 시세 비교", 4));
    notificationRepository.save(notification);

    mockMvc
        .perform(
            put(PATH + "/" + notification.id() + "/read")
                .header("Authorization", "Bearer " + accessTokenIssuer.issue(newUserId())))
        .andExpect(status().isNoContent());

    unreadCount().andExpect(jsonPath("$.count").value(1));
  }

  @Test
  void listWithoutTokenReturnsUnauthorized() throws Exception {
    mockMvc.perform(get(PATH)).andExpect(status().isUnauthorized());
  }

  private ResultActions unreadCount() throws Exception {
    return mockMvc.perform(
        get(PATH + "/unread-count").header("Authorization", "Bearer " + accessToken));
  }

  private UUID newUserId() {
    return registerUserUseCase.register(new RegisterUserCommand(true)).userId();
  }
}
