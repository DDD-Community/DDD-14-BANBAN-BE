package com.banban.ddeulgak.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.banban.ddeulgak.IntegrationTest;
import com.banban.ddeulgak.user.application.port.in.RegisterUserCommand;
import com.banban.ddeulgak.user.application.port.in.RegisterUserUseCase;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

@IntegrationTest
class UserNicknameIntegrationTest {
  private static final String PATH = "/api/v1/users/me/nickname";

  @Autowired MockMvc mvc;
  @Autowired RegisterUserUseCase users;
  @Autowired JsonMapper json;

  @Test
  void assignsDistinctNicknamesAndValidatesChanges() throws Exception {
    var command = new RegisterUserCommand(false);
    UUID first = users.register(command).userId();
    UUID second = users.register(command).userId();
    String firstNickname = nickname(first);
    String secondNickname = nickname(second);

    assertThat(firstNickname).matches("유저[0-9a-f]{8}");
    assertThat(secondNickname).matches("유저[0-9a-f]{8}").isNotEqualTo(firstNickname);

    mvc.perform(
            patch(PATH)
                .with(jwt().jwt(token -> token.subject(first.toString())))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nickname\":\"새이름\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.nickname").value("새이름"));
    mvc.perform(
            patch(PATH)
                .with(jwt().jwt(token -> token.subject(second.toString())))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nickname\":\"새이름\"}"))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("NICKNAME_ALREADY_EXISTS"));
    mvc.perform(
            patch(PATH)
                .with(jwt().jwt(token -> token.subject(second.toString())))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nickname\":\"한\"}"))
        .andExpect(status().isBadRequest());

    assertThat(nickname(first)).isEqualTo("새이름");
    assertThat(nickname(second)).isEqualTo(secondNickname);
  }

  private String nickname(UUID userId) throws Exception {
    var response =
        mvc.perform(get(PATH).with(jwt().jwt(token -> token.subject(userId.toString()))))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse();
    return json.readTree(response.getContentAsByteArray()).path("nickname").asString();
  }
}
