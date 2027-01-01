package com.banban.ddeulgak.reaction;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.banban.ddeulgak.IntegrationTest;
import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas;
import com.banban.ddeulgak.user.application.port.in.RegisterUserCommand;
import com.banban.ddeulgak.user.application.port.in.RegisterUserUseCase;
import com.banban.ddeulgak.user.application.port.in.UserWithdrawn;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

@IntegrationTest
class IdeaReactionIntegrationTest {
  private static final LocalDate DATE = LocalDate.of(2026, 12, 30);
  private static final String REACTIONS = "/api/v1/trend-ideas/card-news/reactions";

  @Autowired MockMvc mvc;
  @Autowired JdbcClient jdbc;
  @Autowired RegisterUserUseCase users;
  @Autowired ApplicationEventPublisher events;
  @MockitoBean TrendIdeas trends;

  private UUID user;
  private UUID other;

  @BeforeEach
  void setUp() {
    jdbc.sql("DELETE FROM idea_reactions").update();
    user = users.register(new RegisterUserCommand(false)).userId();
    other = users.register(new RegisterUserCommand(false)).userId();
    var first = mock(TrendIdeas.Card.class);
    var second = mock(TrendIdeas.Card.class);
    when(first.rank()).thenReturn(1);
    when(second.rank()).thenReturn(2);
    when(trends.find(18, DATE))
        .thenReturn(
            Optional.of(new TrendIdeas.Response(18, "Technology", DATE, List.of(first, second))));
  }

  @Test
  void countsEachTypeSeparatelyAndOncePerUser() throws Exception {
    request(put(REACTIONS + "/USER"), user, 1).andExpect(status().isNoContent());
    request(put(REACTIONS + "/USER"), user, 1).andExpect(status().isNoContent());
    request(put(REACTIONS + "/USER"), other, 1).andExpect(status().isNoContent());
    request(put(REACTIONS + "/BUILDER"), other, 1).andExpect(status().isNoContent());

    expect(user, 1, 2, true, 1, false);
    expect(other, 1, 2, true, 1, true);
    expect(user, 2, 0, false, 0, false);
  }

  @Test
  void removesOnlyMyReactionOfTheType() throws Exception {
    request(put(REACTIONS + "/USER"), user, 1);
    request(put(REACTIONS + "/BUILDER"), user, 1);
    request(put(REACTIONS + "/USER"), other, 1);

    request(delete(REACTIONS + "/USER"), user, 1).andExpect(status().isNoContent());
    request(delete(REACTIONS + "/USER"), user, 1).andExpect(status().isNoContent());

    expect(user, 1, 1, false, 1, true);
  }

  @Test
  @Transactional
  void removesReactionsOfWithdrawnUser() throws Exception {
    request(put(REACTIONS + "/USER"), user, 1);
    request(put(REACTIONS + "/USER"), other, 1);

    events.publishEvent(new UserWithdrawn(user));

    expect(other, 1, 1, true, 0, false);
  }

  @Test
  void rejectsUnknownIdeaAndType() throws Exception {
    request(get(REACTIONS), user, 3).andExpect(status().isNotFound());
    request(put(REACTIONS + "/USER"), user, 3).andExpect(status().isNotFound());
    request(put(REACTIONS + "/OTHER"), user, 1).andExpect(status().isBadRequest());
  }

  private void expect(
      UUID viewer, int rank, int users, boolean asUser, int builders, boolean asBuilder)
      throws Exception {
    request(get(REACTIONS), viewer, rank)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.USER.count").value(users))
        .andExpect(jsonPath("$.USER.reacted").value(asUser))
        .andExpect(jsonPath("$.BUILDER.count").value(builders))
        .andExpect(jsonPath("$.BUILDER.reacted").value(asBuilder));
  }

  private ResultActions request(MockHttpServletRequestBuilder request, UUID viewer, int rank)
      throws Exception {
    return mvc.perform(
        request
            .param("categoryId", "18")
            .param("date", DATE.toString())
            .param("rank", String.valueOf(rank))
            .with(jwt().jwt(token -> token.subject(viewer.toString()))));
  }
}
