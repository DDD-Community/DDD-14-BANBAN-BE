package com.banban.ddeulgak.user.adapter.in.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.banban.ddeulgak.IntegrationTest;
import com.banban.ddeulgak.auth.application.port.out.AccessTokenIssuer;
import com.banban.ddeulgak.user.application.port.in.RegisterUserCommand;
import com.banban.ddeulgak.user.application.port.in.RegisterUserUseCase;
import java.time.LocalTime;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@IntegrationTest
class UserPreferenceControllerTest {

  static final String PATH = "/api/v1/users/me/preferences";

  @Autowired MockMvc mockMvc;
  @Autowired RegisterUserUseCase registerUserUseCase;
  @Autowired AccessTokenIssuer accessTokenIssuer;

  String accessToken;

  @BeforeEach
  void setUp() {
    UUID userId =
        registerUserUseCase
            .register(new RegisterUserCommand("DEV_AI", "PRACTICAL_TOOL", LocalTime.of(9, 0), true))
            .userId();
    accessToken = accessTokenIssuer.issue(userId);
  }

  @Test
  void getReturnsCurrentPreference() throws Exception {
    mockMvc
        .perform(get(PATH).header("Authorization", "Bearer " + accessToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.interestCategory").value("DEV_AI"))
        .andExpect(jsonPath("$.ideaType").value("PRACTICAL_TOOL"))
        .andExpect(jsonPath("$.notificationTime").value("09:00"))
        .andExpect(jsonPath("$.pushEnabled").value(true));
  }

  @Test
  void patchTurnsPushOff() throws Exception {
    patchWith(
            """
            {"pushEnabled": false}
            """)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.pushEnabled").value(false))
        .andExpect(jsonPath("$.interestCategory").value("DEV_AI"));
  }

  @Test
  void patchChangesOnlyGivenFields() throws Exception {
    patchWith(
            """
            {"interestCategory": "FOOD"}
            """)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.interestCategory").value("FOOD"))
        .andExpect(jsonPath("$.ideaType").value("PRACTICAL_TOOL"))
        .andExpect(jsonPath("$.notificationTime").value("09:00"));
  }

  @Test
  void patchWithTimeNotOnTheHourReturnsBadRequest() throws Exception {
    patchWith(
            """
            {"notificationTime": "21:30"}
            """)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
  }

  @Test
  void patchWithUnknownCategoryReturnsBadRequest() throws Exception {
    patchWith(
            """
            {"interestCategory": "UNKNOWN"}
            """)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
  }

  @Test
  void requestWithoutTokenIsUnauthorized() throws Exception {
    mockMvc.perform(get(PATH)).andExpect(status().isUnauthorized());
  }

  @Test
  void unknownUserReturnsNotFound() throws Exception {
    mockMvc
        .perform(
            get(PATH)
                .header("Authorization", "Bearer " + accessTokenIssuer.issue(UUID.randomUUID())))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
  }

  private ResultActions patchWith(String body) throws Exception {
    return mockMvc.perform(
        patch(PATH)
            .header("Authorization", "Bearer " + accessToken)
            .contentType(MediaType.APPLICATION_JSON)
            .content(body));
  }
}
