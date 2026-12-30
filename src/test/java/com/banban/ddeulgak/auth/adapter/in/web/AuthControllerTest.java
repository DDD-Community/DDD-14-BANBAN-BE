package com.banban.ddeulgak.auth.adapter.in.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.banban.ddeulgak.IntegrationTest;
import com.banban.ddeulgak.auth.application.domain.SocialProvider;
import com.banban.ddeulgak.auth.application.port.in.AuthErrorCode;
import com.banban.ddeulgak.auth.application.port.out.AppleTokenRevoker;
import com.banban.ddeulgak.auth.application.port.out.SocialTokenVerifier;
import com.banban.ddeulgak.common.domain.exception.BusinessException;
import com.jayway.jsonpath.JsonPath;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

@IntegrationTest
class AuthControllerTest {

  @Autowired MockMvc mockMvc;
  @Autowired JdbcClient jdbc;
  @MockitoBean SocialTokenVerifier socialTokenVerifier;
  @MockitoBean AppleTokenRevoker appleTokenRevoker;

  String idToken;

  @BeforeEach
  void setUp() {
    idToken = UUID.randomUUID().toString();
    given(socialTokenVerifier.verify(SocialProvider.KAKAO, idToken)).willReturn("kakao-" + idToken);
  }

  @Test
  void registerReturnsCreatedWithAccessToken() throws Exception {
    register()
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.accessToken").exists())
        .andExpect(jsonPath("$.refreshToken").exists());
  }

  @Test
  void registerSavesPushEnabledFromRequest() throws Exception {
    String accessToken =
        JsonPath.read(register().andReturn().getResponse().getContentAsString(), "$.accessToken");

    mockMvc
        .perform(
            MockMvcRequestBuilders.get("/api/v1/users/me/preferences")
                .header("Authorization", "Bearer " + accessToken))
        .andExpect(jsonPath("$.pushEnabled").value(true));
  }

  @Test
  void registerWithoutPushEnabledSavesDefaults() throws Exception {
    String accessToken =
        JsonPath.read(
            post(
                    "/api/v1/auth/register",
                    """
                    {"provider": "KAKAO", "idToken": "%s"}
                    """
                        .formatted(idToken))
                .andReturn()
                .getResponse()
                .getContentAsString(),
            "$.accessToken");

    mockMvc
        .perform(
            MockMvcRequestBuilders.get("/api/v1/users/me/preferences")
                .header("Authorization", "Bearer " + accessToken))
        .andExpect(jsonPath("$.pushEnabled").value(false))
        .andExpect(jsonPath("$.notificationTime").value("08:00"));
  }

  @Test
  void loginAfterRegisterReturnsAccessToken() throws Exception {
    register();

    login().andExpect(status().isOk()).andExpect(jsonPath("$.accessToken").exists());
  }

  @Test
  void loginWithoutRegisterReturnsNotFound() throws Exception {
    login()
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("USER_NOT_REGISTERED"));
  }

  @Test
  void registerTwiceReturnsConflict() throws Exception {
    register();

    register()
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("ALREADY_REGISTERED"));
  }

  @Test
  void invalidSocialTokenReturnsUnauthorized() throws Exception {
    given(socialTokenVerifier.verify(eq(SocialProvider.KAKAO), any()))
        .willThrow(new BusinessException(AuthErrorCode.INVALID_SOCIAL_TOKEN, "invalid"));

    login()
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("INVALID_SOCIAL_TOKEN"));
  }

  @Test
  void unknownProviderReturnsBadRequest() throws Exception {
    post(
            "/api/v1/auth/login",
            """
            {"provider": "NAVER", "idToken": "token"}
            """)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
  }

  @Test
  void missingFieldReturnsBadRequest() throws Exception {
    post(
            "/api/v1/auth/login",
            """
            {"provider": "KAKAO"}
            """)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
  }

  @Test
  void refreshReturnsNewTokenPair() throws Exception {
    String refreshToken = refreshTokenOf(register());

    post("/api/v1/auth/refresh", refreshTokenBody(refreshToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.accessToken").exists())
        .andExpect(jsonPath("$.refreshToken").exists());
  }

  @Test
  void invalidRefreshTokenReturnsUnauthorized() throws Exception {
    post("/api/v1/auth/refresh", refreshTokenBody("unknown"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("INVALID_REFRESH_TOKEN"));
  }

  @Test
  void logoutReturnsNoContent() throws Exception {
    String refreshToken = refreshTokenOf(register());

    post("/api/v1/auth/logout", refreshTokenBody(refreshToken)).andExpect(status().isNoContent());
  }

  @Test
  void withdrawDeletesAccountAndActivity() throws Exception {
    String accessToken = accessTokenOf(register());
    UUID userId =
        jdbc.sql("select user_id from social_accounts where provider_user_id = :id")
            .param("id", "kakao-" + idToken)
            .query(UUID.class)
            .single();
    mockMvc.perform(
        MockMvcRequestBuilders.put("/api/v1/users/me/device-tokens")
            .header("Authorization", "Bearer " + accessToken)
            .contentType(MediaType.APPLICATION_JSON)
            .content(
                """
                {"token": "%s", "platform": "IOS"}
                """
                    .formatted(idToken)));
    jdbc.sql(
            """
            insert into card_comments (id, category_id, run_date, rank, idea_type, author_id, body)
            values (gen_random_uuid(), 1, current_date, 1, 'LEGACY', :userId, 'comment')
            """)
        .param("userId", userId)
        .update();

    withdraw(
            accessToken,
            """
            {"reasons": ["RARELY_USED", "OTHER"], "detail": "detail"}
            """)
        .andExpect(status().isNoContent());

    assertThat(count("user_preferences", "user_id", userId)).isZero();
    assertThat(count("device_tokens", "user_id", userId)).isZero();
    assertThat(count("social_accounts", "user_id", userId)).isZero();
    assertThat(
            jdbc.sql(
                    """
                    select count(*) from card_comments
                    where author_id = :userId and deleted_at is null
                    """)
                .param("userId", userId)
                .query(Long.class)
                .single())
        .isZero();
    assertThat(
            jdbc.sql("select reasons from user_withdrawals where user_id = :userId")
                .param("userId", userId)
                .query(String.class)
                .single())
        .isEqualTo("RARELY_USED,OTHER");
    assertThat(
            jdbc.sql("select nickname from users where id = :userId")
                .param("userId", userId)
                .query(String.class)
                .optional())
        .isEmpty();
  }

  @Test
  void withdrawnUserCannotLoginOrRefresh() throws Exception {
    ResultActions registered = register();
    String refreshToken = refreshTokenOf(registered);
    String accessToken = accessTokenOf(registered);

    withdraw(accessToken, "{}").andExpect(status().isNoContent());

    login()
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("USER_NOT_REGISTERED"));
    post("/api/v1/auth/refresh", refreshTokenBody(refreshToken))
        .andExpect(status().isUnauthorized());
    withdraw(accessToken, "{}")
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("USER_NOT_REGISTERED"));
  }

  @Test
  void appleWithdrawRevokesAppleToken() throws Exception {
    String accessToken = accessTokenOf(registerApple());

    withdraw(
            accessToken,
            """
            {"authorizationCode": "code"}
            """)
        .andExpect(status().isNoContent());

    then(appleTokenRevoker).should().revoke("code", "apple-" + idToken);
  }

  @Test
  void appleWithdrawWithoutAuthorizationCodeReturnsBadRequest() throws Exception {
    String accessToken = accessTokenOf(registerApple());

    withdraw(accessToken, "{}")
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("AUTHORIZATION_CODE_REQUIRED"));
  }

  @Test
  void withdrawWithUnknownReasonReturnsBadRequest() throws Exception {
    String accessToken = accessTokenOf(register());

    withdraw(
            accessToken,
            """
            {"reasons": ["UNKNOWN"]}
            """)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
  }

  private long count(String table, String column, UUID userId) {
    return jdbc.sql("select count(*) from " + table + " where " + column + " = :userId")
        .param("userId", userId)
        .query(Long.class)
        .single();
  }

  private ResultActions withdraw(String accessToken, String body) throws Exception {
    return mockMvc.perform(
        MockMvcRequestBuilders.post("/api/v1/auth/withdraw")
            .header("Authorization", "Bearer " + accessToken)
            .contentType(MediaType.APPLICATION_JSON)
            .content(body));
  }

  private ResultActions registerApple() throws Exception {
    given(socialTokenVerifier.verify(SocialProvider.APPLE, idToken)).willReturn("apple-" + idToken);
    return post(
        "/api/v1/auth/register",
        """
        {"provider": "APPLE", "idToken": "%s"}
        """
            .formatted(idToken));
  }

  private static String accessTokenOf(ResultActions result) throws Exception {
    return JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.accessToken");
  }

  private static String refreshTokenOf(ResultActions result) throws Exception {
    return JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.refreshToken");
  }

  private static String refreshTokenBody(String refreshToken) {
    return """
    {"refreshToken": "%s"}
    """
        .formatted(refreshToken);
  }

  private ResultActions login() throws Exception {
    return post(
        "/api/v1/auth/login",
        """
        {"provider": "KAKAO", "idToken": "%s"}
        """
            .formatted(idToken));
  }

  private ResultActions register() throws Exception {
    return post(
        "/api/v1/auth/register",
        """
        {"provider": "KAKAO", "idToken": "%s", "pushEnabled": true}
        """
            .formatted(idToken));
  }

  private ResultActions post(String path, String body) throws Exception {
    return mockMvc.perform(
        MockMvcRequestBuilders.post(path).contentType(MediaType.APPLICATION_JSON).content(body));
  }
}
