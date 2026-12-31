package com.banban.ddeulgak.trendidea;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.banban.ddeulgak.IntegrationTest;
import com.banban.ddeulgak.trendidea.application.domain.Article;
import com.banban.ddeulgak.trendidea.application.domain.ArticleSignal;
import com.banban.ddeulgak.trendidea.application.domain.IdeaDraft;
import com.banban.ddeulgak.trendidea.application.domain.IdeaDraft.Feature;
import com.banban.ddeulgak.trendidea.application.domain.TrendCategory;
import com.banban.ddeulgak.trendidea.application.port.in.PrepareIdeas;
import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas.Response;
import com.banban.ddeulgak.trendidea.application.port.out.ArticleSource;
import com.banban.ddeulgak.trendidea.application.port.out.ArticleStore;
import com.banban.ddeulgak.trendidea.application.port.out.IdeaWriter;
import com.banban.ddeulgak.trendidea.application.port.out.IdeaWriter.Source;
import com.banban.ddeulgak.trendidea.application.port.out.TrendIdeaStore;
import com.banban.ddeulgak.user.application.port.in.RegisterUserCommand;
import com.banban.ddeulgak.user.application.port.in.RegisterUserUseCase;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@IntegrationTest
class IdeaPreparationIntegrationTest {
  private static final int CATEGORY = 99;
  private static final String CARD_NEWS = "/api/v1/trend-ideas/card-news";

  private final LocalDate today = LocalDate.now(ZoneId.of("Asia/Seoul"));

  @Autowired PrepareIdeas ideas;
  @Autowired TrendIdeaStore trends;
  @Autowired RegisterUserUseCase users;
  @Autowired JdbcTemplate jdbc;
  @Autowired MockMvc mvc;
  @MockitoBean ArticleStore articles;
  @MockitoBean ArticleSource source;
  @MockitoBean IdeaWriter writer;

  @BeforeEach
  void setUp() {
    jdbc.update("DELETE FROM trend_idea_snapshot WHERE category_id = ?", CATEGORY);
    when(articles.published(any(), any())).thenReturn(List.of(article(1), article(2)));
    when(source.body(any())).thenReturn("본문");
    when(writer.screen(any()))
        .thenAnswer(call ->
            call.<List<Article>>getArgument(0).stream()
                .map(article -> new ArticleSignal(article, "불편", "사람", "불편"))
                .toList());
    when(writer.group(any()))
        .thenAnswer(
            call -> call.<List<ArticleSignal>>getArgument(0).stream().map(List::of).toList());
    when(writer.write(any()))
        .thenAnswer(call ->
            Optional.of(draft(call.<List<Source>>getArgument(0).getFirst().signal().article())));
  }

  @Test
  void showsPreparedCardOnItsDateAndKeepsBookmarksAndComments() throws Exception {
    trends.save(
        List.of(new Response(CATEGORY, "Etc", today.minusDays(1), List.of(), "MEME_TREND")));

    ideas.prepare(today, 2);

    for (int count = 0; count < 3; count++) {
      var user = as(users.register(new RegisterUserCommand(false)).userId());
      mvc.perform(get(CARD_NEWS + "/recent").with(user))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.ideas.length()").value(1))
          .andExpect(jsonPath("$.ideas[0].categoryId").value(CATEGORY))
          .andExpect(jsonPath("$.ideas[0].date").value(today.toString()))
          .andExpect(jsonPath("$.ideas[0].rank").value(1))
          .andExpect(jsonPath("$.ideas[0].ideaName").value("이름"))
          .andExpect(jsonPath("$.ideas[0].solution").value("해결"));
      mvc.perform(get(CARD_NEWS).param("categoryId", "99").with(user))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.date").value(today.toString()))
          .andExpect(jsonPath("$.cards.length()").value(1));
      mvc.perform(get(CARD_NEWS + "/detail" + card(today)).with(user))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.ideas[0].description").value("설명"))
          .andExpect(jsonPath("$.ideas[0].happening").value("현황"))
          .andExpect(jsonPath("$.ideas[0].pain").value("불편"))
          .andExpect(jsonPath("$.ideas[0].solution").value("해결"))
          .andExpect(jsonPath("$.ideas[0].features[0].reason").value("할 수 있어요"))
          .andExpect(jsonPath("$.card.increasePercentage").isEmpty())
          .andExpect(jsonPath("$.card.sources[0].press").value("언론사"))
          .andExpect(jsonPath("$.card.sources[0].publishedAt").value("1970-01-01"));
      mvc.perform(get(CARD_NEWS + "/detail" + card(today.plusDays(1))).with(user))
          .andExpect(status().isNotFound());
      mvc.perform(
              post(CARD_NEWS + "/comments" + card(today))
                  .with(user)
                  .contentType(MediaType.APPLICATION_JSON)
                  .content("{\"body\":\"댓글\"}"))
          .andExpect(status().isCreated());
      mvc.perform(
              post("/api/v1/bookmarks")
                  .with(user)
                  .contentType(MediaType.APPLICATION_JSON)
                  .content("{\"categoryId\":99,\"date\":\"%s\",\"rank\":1}".formatted(today)))
          .andExpect(status().is2xxSuccessful());
    }
    assertThat(
            jdbc.queryForList(
                """
                SELECT content #>> '{card,cardNews,idea,happening}' FROM bookmarks
                WHERE category_id = ?
                """,
                String.class,
                CATEGORY))
        .containsExactly("현황", "현황", "현황");
  }

  @Test
  void doesNotPrepareTheSameDatesAgain() {
    ideas.prepare(today, 2);
    clearInvocations(writer);

    ideas.prepare(today, 2);

    verifyNoInteractions(writer);
  }

  @Test
  void usesEachArticleOnlyOnce() {
    ideas.prepare(today, 1);
    when(articles.published(any(), any())).thenReturn(List.of(article(1), article(2), article(3)));
    clearInvocations(writer);

    ideas.prepare(today.plusDays(1), 1);

    verify(writer).screen(List.of(article(3)));
  }

  @Test
  void savesNothingWhenPreparationFails() {
    when(writer.findSimilar(any())).thenThrow(new IllegalStateException("Gemini HTTP 503"));

    assertThatThrownBy(() -> ideas.prepare(today, 2)).hasMessage("Gemini HTTP 503");

    assertThat(
            jdbc.queryForObject(
                "SELECT count(*) FROM trend_idea_snapshot WHERE category_id = ?",
                Integer.class,
                CATEGORY))
        .isZero();
  }

  private String card(LocalDate date) {
    return "?categoryId=99&rank=1&date=" + date;
  }

  private RequestPostProcessor as(UUID userId) {
    return jwt().jwt(token -> token.subject(userId.toString()));
  }

  private Article article(int id) {
    return new Article(
        "https://example.com/" + id, "언론사", "제목 " + id, "앞부분", Instant.ofEpochSecond(id), null);
  }

  private IdeaDraft draft(Article article) {
    return new IdeaDraft(
        TrendCategory.ETC,
        article.title(),
        "설명",
        "질문?",
        "이름",
        "현황",
        List.of(1),
        "사람",
        "불편",
        "해결",
        List.of(new Feature("가", "할 수 있어요"), new Feature("나", "할 수 있어요")));
  }
}
