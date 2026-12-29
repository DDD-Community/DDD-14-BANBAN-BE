package com.banban.ddeulgak.bookmark.adapter.in.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.banban.ddeulgak.IntegrationTest;
import com.banban.ddeulgak.auth.application.port.out.AccessTokenIssuer;
import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas.Card;
import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas.Citation;
import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas.Interest;
import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas.Response;
import com.banban.ddeulgak.user.application.port.in.RegisterUserCommand;
import com.banban.ddeulgak.user.application.port.in.RegisterUserUseCase;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.json.JsonMapper;

@IntegrationTest
class BookmarkControllerTest {

  static final String PATH = "/api/v1/bookmarks";
  static final int CATEGORY_ID = 9001;
  static final LocalDate DATE = LocalDate.of(2026, 1, 1);

  @Autowired MockMvc mockMvc;
  @Autowired RegisterUserUseCase registerUserUseCase;
  @Autowired AccessTokenIssuer accessTokenIssuer;
  @Autowired JdbcTemplate jdbcTemplate;
  @Autowired JsonMapper jsonMapper;

  String accessToken;

  @BeforeEach
  void setUp() {
    accessToken = newUserToken();
    saveSnapshot(DATE, "MCP 서버", "MCP 서버 비교 보드");
  }

  @Test
  void saveCopiesIdeaIntoBookmarks() throws Exception {
    save(DATE, 1).andExpect(status().isCreated()).andExpect(jsonPath("$.id").isString());

    list(accessToken)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.count").value(1))
        .andExpect(jsonPath("$.items[0].categoryId").value(CATEGORY_ID))
        .andExpect(jsonPath("$.items[0].categoryName").value("개발 · AI 도구"))
        .andExpect(jsonPath("$.items[0].date").value("2026-01-01"))
        .andExpect(jsonPath("$.items[0].savedAt").isNotEmpty())
        .andExpect(jsonPath("$.items[0].card.keyword").value("MCP 서버"))
        .andExpect(jsonPath("$.items[0].card.aiAnalysis.rank").value(1))
        .andExpect(jsonPath("$.items[0].card.aiAnalysis.idea").value("MCP 서버 비교 보드"))
        .andExpect(jsonPath("$.items[0].card.sources[0].url").value("https://example.com/mcp"));
  }

  @Test
  void bookmarkKeepsContentAfterSnapshotIsOverwritten() throws Exception {
    LocalDate date = LocalDate.of(2026, 1, 2);
    saveSnapshot(date, "MCP 서버", "MCP 서버 비교 보드");
    save(date, 1).andExpect(status().isCreated());

    saveSnapshot(date, "두쫀쿠", "두쫀쿠 재고 제보 지도");

    list(accessToken)
        .andExpect(jsonPath("$.items[0].card.keyword").value("MCP 서버"))
        .andExpect(jsonPath("$.items[0].card.aiAnalysis.idea").value("MCP 서버 비교 보드"));
  }

  @Test
  void listShowsLatestSavedFirst() throws Exception {
    save(DATE, 1).andExpect(status().isCreated());
    save(DATE, 2).andExpect(status().isCreated());

    list(accessToken)
        .andExpect(jsonPath("$.count").value(2))
        .andExpect(jsonPath("$.items[0].card.aiAnalysis.rank").value(2))
        .andExpect(jsonPath("$.items[1].card.aiAnalysis.rank").value(1));
  }

  @Test
  void savingSameIdeaTwiceReturnsConflict() throws Exception {
    save(DATE, 1).andExpect(status().isCreated());

    save(DATE, 1)
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("ALREADY_BOOKMARKED"));
  }

  @Test
  void savingUnknownIdeaReturnsNotFound() throws Exception {
    save(DATE, 99)
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("IDEA_NOT_FOUND"));
    save(LocalDate.of(2000, 1, 1), 1)
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("IDEA_NOT_FOUND"));
  }

  @Test
  void saveWithoutDateReturnsBadRequest() throws Exception {
    mockMvc
        .perform(
            post(PATH)
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {"categoryId": %d, "rank": 1}
                    """
                        .formatted(CATEGORY_ID)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
  }

  @Test
  void deleteRemovesOnlyOwnSelectedBookmarks() throws Exception {
    String first = savedId(save(DATE, 1));
    String second = savedId(save(DATE, 2));
    String otherToken = newUserToken();
    String others = savedId(save(otherToken, DATE, 1));

    deleteBookmarks(accessToken, first, others).andExpect(status().isNoContent());

    list(accessToken)
        .andExpect(jsonPath("$.count").value(1))
        .andExpect(jsonPath("$.items[0].id").value(second));
    list(otherToken).andExpect(jsonPath("$.count").value(1));
  }

  @Test
  void deleteWithoutIdsReturnsBadRequest() throws Exception {
    deleteBookmarks(accessToken)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
  }

  @Test
  void requestWithoutTokenIsUnauthorized() throws Exception {
    mockMvc.perform(get(PATH)).andExpect(status().isUnauthorized());
  }

  private String newUserToken() {
    UUID userId =
        registerUserUseCase
            .register(new RegisterUserCommand("DEV_AI", "PRACTICAL_TOOL", LocalTime.of(9, 0), true))
            .userId();
    return accessTokenIssuer.issue(userId);
  }

  private void saveSnapshot(LocalDate date, String keyword, String idea) {
    Response snapshot =
        new Response(
            CATEGORY_ID,
            "개발 · AI 도구",
            date,
            List.of(card(1, keyword, idea), card(2, "러닝크루", "동네 러닝 크루 매칭")));
    jdbcTemplate.update(
        "INSERT INTO trend_idea_batch (run_date) VALUES (?) ON CONFLICT DO NOTHING", date);
    jdbcTemplate.update(
        """
        INSERT INTO trend_idea_snapshot (category_id, run_date, payload)
        VALUES (?, ?, CAST(? AS jsonb))
        ON CONFLICT (category_id, idea_type, run_date) DO UPDATE SET payload = EXCLUDED.payload
        """,
        CATEGORY_ID,
        date,
        jsonMapper.writeValueAsString(snapshot));
  }

  private static Card card(int rank, String keyword, String idea) {
    return new Card(
        rank,
        keyword,
        2000L,
        300L,
        Instant.EPOCH,
        List.of(new Interest(LocalDate.of(2025, 12, 31), 100)),
        "배경",
        "반응",
        "불편",
        idea,
        "고객",
        List.of("기능"),
        List.of(new Citation("news", "소식", "발췌문", "https://example.com/mcp", null)),
        null,
        null);
  }

  private ResultActions save(LocalDate date, int rank) throws Exception {
    return save(accessToken, date, rank);
  }

  private ResultActions save(String token, LocalDate date, int rank) throws Exception {
    return mockMvc.perform(
        post(PATH)
            .header("Authorization", "Bearer " + token)
            .contentType(MediaType.APPLICATION_JSON)
            .content(
                """
                {"categoryId": %d, "date": "%s", "rank": %d}
                """
                    .formatted(CATEGORY_ID, date, rank)));
  }

  private ResultActions list(String token) throws Exception {
    return mockMvc.perform(get(PATH).header("Authorization", "Bearer " + token));
  }

  private ResultActions deleteBookmarks(String token, String... ids) throws Exception {
    return mockMvc.perform(
        delete(PATH).header("Authorization", "Bearer " + token).param("ids", ids));
  }

  private String savedId(ResultActions result) throws Exception {
    return jsonMapper
        .readTree(result.andReturn().getResponse().getContentAsString())
        .get("id")
        .asString();
  }
}
