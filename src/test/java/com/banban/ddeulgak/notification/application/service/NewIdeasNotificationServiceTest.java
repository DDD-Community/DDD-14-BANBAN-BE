package com.banban.ddeulgak.notification.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.banban.ddeulgak.IntegrationTest;
import com.banban.ddeulgak.notification.application.domain.PushMessage;
import com.banban.ddeulgak.notification.application.port.in.RegisterDeviceTokenCommand;
import com.banban.ddeulgak.notification.application.port.in.RegisterDeviceTokenUseCase;
import com.banban.ddeulgak.notification.application.port.in.SendNewIdeasNotificationsUseCase;
import com.banban.ddeulgak.notification.application.port.out.PushResult;
import com.banban.ddeulgak.notification.application.port.out.PushSender;
import com.banban.ddeulgak.trendidea.application.port.in.GenerateCardNews.CardNews;
import com.banban.ddeulgak.trendidea.application.port.in.GenerateCardNews.CardNewsIdea;
import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas.Card;
import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas.Response;
import com.banban.ddeulgak.user.application.port.in.GetPushTargetsUseCase;
import com.banban.ddeulgak.user.application.port.in.RegisterUserCommand;
import com.banban.ddeulgak.user.application.port.in.RegisterUserUseCase;
import com.banban.ddeulgak.user.application.port.in.UpdateUserPreferenceCommand;
import com.banban.ddeulgak.user.application.port.in.UpdateUserPreferenceUseCase;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import tools.jackson.databind.json.JsonMapper;

@IntegrationTest
class NewIdeasNotificationServiceTest {

  static final int SPORTS_CATEGORY_ID = 17;
  static final LocalDate IDEA_DATE = LocalDate.of(2026, 12, 29);
  static final LocalTime NOTIFICATION_TIME = LocalTime.of(3, 0);

  @Autowired SendNewIdeasNotificationsUseCase sendNewIdeasNotificationsUseCase;
  @Autowired RegisterUserUseCase registerUserUseCase;
  @Autowired GetPushTargetsUseCase getPushTargetsUseCase;
  @Autowired UpdateUserPreferenceUseCase updateUserPreferenceUseCase;
  @Autowired RegisterDeviceTokenUseCase registerDeviceTokenUseCase;
  @Autowired JdbcTemplate jdbcTemplate;
  @Autowired JsonMapper jsonMapper;
  @MockitoBean PushSender pushSender;

  @BeforeEach
  void setUp() {
    jdbcTemplate.update("delete from device_tokens");
    saveSnapshot(
        card(1, "러닝 크루", "동네 러닝 코치 1회권"), card(2, "프로야구 개막", null), card(3, "풋살장 예약", null));
    when(pushSender.send(any(), any())).thenReturn(new PushResult(List.of()));
  }

  @Test
  void sendsIdeasOfTheDateToUsersWhoseNotificationTimeMatches() {
    String token = registerDevice(newUser(NOTIFICATION_TIME, true));

    sendNewIdeasNotificationsUseCase.send(IDEA_DATE, NOTIFICATION_TIME);

    ArgumentCaptor<PushMessage> message = ArgumentCaptor.forClass(PushMessage.class);
    verify(pushSender).send(eq(List.of(token)), message.capture());
    assertThat(message.getValue().body()).isEqualTo("동네 러닝 코치 1회권 외 2개의 아이디어가 도착했어요");
    assertThat(message.getValue().title()).isEqualTo("오늘의 새 아이디어");
    assertThat(message.getValue().data())
        .containsEntry("type", "DAILY_IDEA")
        .containsEntry("date", "2026-12-29")
        .containsKey("notificationId");
  }

  @Test
  void keepsTheNotificationEvenWithoutADevice() {
    UUID userId = newUser(NOTIFICATION_TIME, true);

    sendNewIdeasNotificationsUseCase.send(IDEA_DATE, NOTIFICATION_TIME);

    verify(pushSender, never()).send(any(), any());
    assertThat(
            jdbcTemplate.queryForObject(
                "select body from notifications where user_id = ?", String.class, userId))
        .isEqualTo("동네 러닝 코치 1회권 외 2개");
  }

  @Test
  void doesNotSendSameIdeasTwice() {
    registerDevice(newUser(NOTIFICATION_TIME, true));

    sendNewIdeasNotificationsUseCase.send(IDEA_DATE, NOTIFICATION_TIME);
    sendNewIdeasNotificationsUseCase.send(IDEA_DATE, NOTIFICATION_TIME);

    verify(pushSender, times(1)).send(any(), any());
  }

  @Test
  void skipsUsersWithOtherNotificationTimeOrPushDisabled() {
    registerDevice(newUser(LocalTime.of(4, 0), true));
    registerDevice(newUser(NOTIFICATION_TIME, false));

    sendNewIdeasNotificationsUseCase.send(IDEA_DATE, NOTIFICATION_TIME);

    verify(pushSender, never()).send(any(), any());
  }

  @Test
  void notificationTimeChangeAppliesFromTheNextDay() {
    UUID userId = newUser(NOTIFICATION_TIME, true);
    LocalDate today = LocalDate.now(ZoneId.of("Asia/Seoul"));

    assertThat(getPushTargetsUseCase.getUserIds(today, LocalTime.of(8, 0))).contains(userId);
    assertThat(getPushTargetsUseCase.getUserIds(today, NOTIFICATION_TIME)).doesNotContain(userId);
    assertThat(getPushTargetsUseCase.getUserIds(today.plusDays(1), NOTIFICATION_TIME))
        .contains(userId);
  }

  @Test
  void deletesTokensReportedAsUnregistered() {
    String token = registerDevice(newUser(NOTIFICATION_TIME, true));
    when(pushSender.send(any(), any())).thenReturn(new PushResult(List.of(token)));

    sendNewIdeasNotificationsUseCase.send(IDEA_DATE, NOTIFICATION_TIME);

    assertThat(
            jdbcTemplate.queryForObject(
                "select count(*) from device_tokens where token = ?", Integer.class, token))
        .isZero();
  }

  private UUID newUser(LocalTime notificationTime, boolean pushEnabled) {
    UUID userId = registerUserUseCase.register(new RegisterUserCommand(pushEnabled)).userId();
    updateUserPreferenceUseCase.update(
        new UpdateUserPreferenceCommand(userId, notificationTime, null, null));
    return userId;
  }

  private String registerDevice(UUID userId) {
    String token = "fcm-" + UUID.randomUUID();
    registerDeviceTokenUseCase.register(new RegisterDeviceTokenCommand(userId, token, "IOS"));
    return token;
  }

  private void saveSnapshot(Card... cards) {
    Response snapshot = new Response(SPORTS_CATEGORY_ID, "Sports", IDEA_DATE, List.of(cards));
    jdbcTemplate.update(
        "INSERT INTO trend_idea_batch (run_date) VALUES (?) ON CONFLICT DO NOTHING", IDEA_DATE);
    jdbcTemplate.update(
        """
        INSERT INTO trend_idea_snapshot (category_id, idea_type, run_date, payload)
        VALUES (?, 'LEGACY', ?, CAST(? AS jsonb))
        ON CONFLICT (category_id, idea_type, run_date) DO UPDATE SET payload = EXCLUDED.payload
        """,
        SPORTS_CATEGORY_ID,
        IDEA_DATE,
        jsonMapper.writeValueAsString(snapshot));
  }

  private static Card card(int rank, String keyword, String ideaName) {
    return new Card(
        rank,
        keyword,
        2000L,
        300L,
        Instant.EPOCH,
        List.of(),
        "배경",
        "반응",
        "불편",
        "아이디어 설명",
        "고객",
        List.of("기능"),
        List.of(),
        ideaName == null ? null : new CardNews("제목", List.of(), idea(keyword, ideaName)),
        null);
  }

  private static CardNewsIdea idea(String keyword, String ideaName) {
    return new CardNewsIdea(
        keyword, null, null, null, null, ideaName, null, null, null, null, null, List.of(), null,
        null, List.of(), 1, null, null, null, null);
  }
}
