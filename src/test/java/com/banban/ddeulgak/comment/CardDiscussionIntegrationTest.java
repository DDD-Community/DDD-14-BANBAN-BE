package com.banban.ddeulgak.comment;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.banban.ddeulgak.IntegrationTest;
import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas;
import com.banban.ddeulgak.user.application.port.in.RegisterUserCommand;
import com.banban.ddeulgak.user.application.port.in.RegisterUserUseCase;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import tools.jackson.databind.json.JsonMapper;

@IntegrationTest
class CardDiscussionIntegrationTest {
  private static final LocalDate DATE = LocalDate.of(2026, 12, 28);
  private static final String COMMENTS =
      "/api/v1/trend-ideas/card-news/comments?categoryId=18&date=" + DATE + "&rank=1";

  @Autowired MockMvc mvc;
  @Autowired JsonMapper json;
  @Autowired RegisterUserUseCase users;
  @MockitoBean TrendIdeas trends;

  @Test
  void threadsUseCurrentNicknamesAndRespectHeartsReportsAndBlocks() throws Exception {
    var command = new RegisterUserCommand(false);
    UUID author = users.register(command).userId();
    UUID viewer = users.register(command).userId();
    var card = mock(TrendIdeas.Card.class);
    when(card.rank()).thenReturn(1);
    var snapshot = new TrendIdeas.Response(18, "Technology", DATE, List.of(card), "MEME_TREND");
    when(trends.find(18, DATE)).thenReturn(Optional.of(snapshot));

    var response = mvc.perform(post(COMMENTS).with(as(author))
            .contentType(MediaType.APPLICATION_JSON).content("{\"body\":\"첫 댓글\"}"))
        .andExpect(status().isCreated())
        .andReturn().getResponse();
    String id = json.readTree(response.getContentAsByteArray()).path("id").asString();
    String comment = "/api/v1/comments/" + id;
    mvc.perform(post(COMMENTS).with(as(viewer)).contentType(MediaType.APPLICATION_JSON)
            .content("{\"body\":\"답글\",\"parentId\":\"" + id + "\"}"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.parentId").value(id));
    mvc.perform(get("/api/v1/notifications").with(as(author)))
        .andExpect(jsonPath("$.notifications[0].type").value("REPLY"))
        .andExpect(jsonPath("$.notifications[0].body").value("답글"));

    mvc.perform(patch("/api/v1/users/me/nickname").with(as(author))
            .contentType(MediaType.APPLICATION_JSON).content("{\"nickname\":\"바꾼이름\"}"))
        .andExpect(status().isOk());
    for (int repeat = 0; repeat < 2; repeat++) {
      mvc.perform(put(comment + "/heart").with(as(viewer))).andExpect(status().isNoContent());
      mvc.perform(post(comment + "/reports").with(as(viewer))
              .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"검토 요청\"}"))
          .andExpect(status().isNoContent());
    }
    mvc.perform(get(COMMENTS).with(as(viewer)))
        .andExpect(jsonPath("$[0].nickname").value("바꾼이름"))
        .andExpect(jsonPath("$[0].heartCount").value(1))
        .andExpect(jsonPath("$[0].hearted").value(true))
        .andExpect(jsonPath("$[1].parentId").value(id));
    mvc.perform(delete(comment + "/heart").with(as(viewer))).andExpect(status().isNoContent());
    mvc.perform(delete(comment).with(as(viewer))).andExpect(status().isNotFound());

    String block = "/api/v1/users/me/blocks/" + author;
    mvc.perform(put(block).with(as(viewer))).andExpect(status().isNoContent());
    mvc.perform(get(COMMENTS).with(as(viewer))).andExpect(jsonPath("$.length()").value(0));
    mvc.perform(put(comment + "/heart").with(as(viewer))).andExpect(status().isNotFound());
    mvc.perform(delete(block).with(as(viewer))).andExpect(status().isNoContent());

    String mine = "/api/v1/users/me/comments";
    mvc.perform(get(mine).with(as(author)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(1))
        .andExpect(jsonPath("$[0].id").value(id))
        .andExpect(jsonPath("$[0].nickname").value("바꾼이름"))
        .andExpect(jsonPath("$[0].categoryId").value(18))
        .andExpect(jsonPath("$[0].date").value(DATE.toString()))
        .andExpect(jsonPath("$[0].rank").value(1));
    mvc.perform(get(mine).with(as(viewer)))
        .andExpect(jsonPath("$.length()").value(1))
        .andExpect(jsonPath("$[0].parentId").value(id));

    mvc.perform(delete(comment).with(as(author))).andExpect(status().isNoContent());
    mvc.perform(get(mine).with(as(author))).andExpect(jsonPath("$.length()").value(0));
    mvc.perform(get(COMMENTS).with(as(viewer)))
        .andExpect(jsonPath("$[0].deleted").value(true))
        .andExpect(jsonPath("$[0].body").isEmpty())
        .andExpect(jsonPath("$[1].parentId").value(id));
  }

  private static RequestPostProcessor as(UUID id) {
    return jwt().jwt(token -> token.subject(id.toString()));
  }
}
