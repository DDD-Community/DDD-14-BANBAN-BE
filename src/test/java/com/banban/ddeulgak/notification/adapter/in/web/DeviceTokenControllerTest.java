package com.banban.ddeulgak.notification.adapter.in.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.banban.ddeulgak.IntegrationTest;
import com.banban.ddeulgak.auth.application.port.out.AccessTokenIssuer;
import com.banban.ddeulgak.user.application.port.in.RegisterUserCommand;
import com.banban.ddeulgak.user.application.port.in.RegisterUserUseCase;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@IntegrationTest
class DeviceTokenControllerTest {

  static final String PATH = "/api/v1/users/me/device-tokens";

  @Autowired MockMvc mockMvc;
  @Autowired RegisterUserUseCase registerUserUseCase;
  @Autowired AccessTokenIssuer accessTokenIssuer;
  @Autowired JdbcTemplate jdbcTemplate;

  UUID userId;
  String accessToken;
  String deviceToken;

  @BeforeEach
  void setUp() {
    userId = newUserId();
    accessToken = accessTokenIssuer.issue(userId);
    deviceToken = "fcm-" + UUID.randomUUID();
  }

  @Test
  void registerStoresDeviceToken() throws Exception {
    register(accessToken, deviceToken, "IOS").andExpect(status().isNoContent());

    assertThat(stored(deviceToken))
        .singleElement()
        .satisfies(row -> {
          assertThat(row.get("user_id")).isEqualTo(userId);
          assertThat(row.get("platform")).isEqualTo("IOS");
        });
  }

  @Test
  void registeringSameTokenTwiceKeepsOneRow() throws Exception {
    register(accessToken, deviceToken, "IOS").andExpect(status().isNoContent());
    register(accessToken, deviceToken, "IOS").andExpect(status().isNoContent());

    assertThat(stored(deviceToken)).hasSize(1);
  }

  @Test
  void registeringTokenOfAnotherUserMovesItToCurrentUser() throws Exception {
    UUID otherUserId = newUserId();
    register(accessToken, deviceToken, "ANDROID").andExpect(status().isNoContent());

    register(accessTokenIssuer.issue(otherUserId), deviceToken, "ANDROID")
        .andExpect(status().isNoContent());

    assertThat(stored(deviceToken))
        .singleElement()
        .satisfies(row -> assertThat(row.get("user_id")).isEqualTo(otherUserId));
  }

  @Test
  void registerWithUnknownPlatformReturnsBadRequest() throws Exception {
    register(accessToken, deviceToken, "WEB")
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
  }

  @Test
  void registerWithBlankTokenReturnsBadRequest() throws Exception {
    register(accessToken, " ", "IOS")
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
  }

  @Test
  void deleteRemovesDeviceToken() throws Exception {
    register(accessToken, deviceToken, "IOS").andExpect(status().isNoContent());

    deleteToken(accessToken, deviceToken).andExpect(status().isNoContent());

    assertThat(stored(deviceToken)).isEmpty();
  }

  @Test
  void deleteDoesNotRemoveTokenOfAnotherUser() throws Exception {
    register(accessToken, deviceToken, "IOS").andExpect(status().isNoContent());

    deleteToken(accessTokenIssuer.issue(newUserId()), deviceToken)
        .andExpect(status().isNoContent());

    assertThat(stored(deviceToken)).hasSize(1);
  }

  @Test
  void deleteUnknownTokenReturnsNoContent() throws Exception {
    deleteToken(accessToken, deviceToken).andExpect(status().isNoContent());
  }

  @Test
  void deleteWithoutTokenReturnsBadRequest() throws Exception {
    mockMvc
        .perform(delete(PATH).header("Authorization", "Bearer " + accessToken))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
  }

  @Test
  void requestWithoutAccessTokenIsUnauthorized() throws Exception {
    mockMvc.perform(delete(PATH).param("token", deviceToken)).andExpect(status().isUnauthorized());
  }

  private UUID newUserId() {
    return registerUserUseCase
        .register(new RegisterUserCommand("DEV_AI", "PRACTICAL_TOOL", LocalTime.of(9, 0), true))
        .userId();
  }

  private List<Map<String, Object>> stored(String token) {
    return jdbcTemplate.queryForList(
        "select user_id, platform from device_tokens where token = ?", token);
  }

  private ResultActions register(String accessToken, String token, String platform)
      throws Exception {
    return mockMvc.perform(
        put(PATH)
            .header("Authorization", "Bearer " + accessToken)
            .contentType(MediaType.APPLICATION_JSON)
            .content(
                """
                {"token": "%s", "platform": "%s"}
                """
                    .formatted(token, platform)));
  }

  private ResultActions deleteToken(String accessToken, String token) throws Exception {
    return mockMvc.perform(
        delete(PATH).header("Authorization", "Bearer " + accessToken).param("token", token));
  }
}
