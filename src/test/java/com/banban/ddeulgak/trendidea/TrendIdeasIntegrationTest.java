package com.banban.ddeulgak.trendidea;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.banban.ddeulgak.IntegrationTest;
import com.banban.ddeulgak.trendidea.application.port.in.GenerateCardNews.CardNews;
import com.banban.ddeulgak.trendidea.application.port.in.GenerateCardNews.CardNewsIdea;
import com.banban.ddeulgak.trendidea.application.port.in.GenerateCardNews.Feature;
import com.banban.ddeulgak.trendidea.application.port.in.GenerateCardNews.Slide;
import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas.Card;
import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas.Citation;
import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas.Interest;
import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas.Response;
import com.banban.ddeulgak.trendidea.application.port.out.TrendIdeaStore;
import com.banban.ddeulgak.user.application.port.in.RegisterUserCommand;
import com.banban.ddeulgak.user.application.port.in.RegisterUserUseCase;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

@IntegrationTest
@Transactional
class TrendIdeasIntegrationTest {
  private static final LocalDate DATE = LocalDate.of(2026, 12, 6);
  private static final String IDEAS = "/api/v1/trend-ideas";
  private static final String CARD_NEWS = IDEAS + "/card-news";
  private static final String IMAGE_URL =
      "https://drive.google.com/file/d/1E5ctxoV8W7rkKPeB8_-yucN5KZGK8ITh/view?usp=drive_link";

  @Autowired MockMvc mvc;
  @Autowired TrendIdeaStore store;
  @Autowired RegisterUserUseCase users;
  @Autowired JdbcTemplate jdbc;

  private RequestPostProcessor toolUser;

  @BeforeEach
  void setUp() {
    toolUser = user("PRACTICAL_TOOL");
    store.save(
        List.of(
            new Response(18, "Technology", DATE, List.of(card("도구")), "PRACTICAL_TOOL"),
            new Response(18, "Technology", DATE, List.of(card("밈")), "MEME_TREND")));
  }

  @Test
  void readsStoredCardsOfTheUsersIdeaType() throws Exception {
    mvc.perform(get(IDEAS).param("categoryId", "18").with(toolUser))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.date").value(DATE.toString()))
        .andExpect(jsonPath("$.cards[0].keyword").value("갤럭시"))
        .andExpect(jsonPath("$.cards[0].aiAnalysis.rank").value(1))
        .andExpect(jsonPath("$.cards[0].aiAnalysis.idea").value("도구"))
        .andExpect(jsonPath("$.cards[0].increasePercentage").value(1400))
        .andExpect(jsonPath("$.cards[0].rank").doesNotExist())
        .andExpect(jsonPath("$.cards[0].sources[0].url").value("https://example.com/galaxy"));
    mvc.perform(get(IDEAS).param("categoryId", "18").with(user("MEME_TREND")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.cards[0].aiAnalysis.idea").value("밈"));
    mvc.perform(get(IDEAS).param("categoryId", "999").with(toolUser))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.cards").isEmpty());
  }

  @Test
  void readsStoredCardNews() throws Exception {
    mvc.perform(get(CARD_NEWS).param("categoryId", "18").with(toolUser))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.cards.length()").value(1))
        .andExpect(jsonPath("$.cards[0].rank").value(1))
        .andExpect(jsonPath("$.cards[0].imageKey").value("DEV_AI"))
        .andExpect(jsonPath("$.cards[0].keywordSource").value("GOOGLE_TRENDS"))
        .andExpect(jsonPath("$.cards[0].imageUrl").value(IMAGE_URL));
    mvc.perform(get(CARD_NEWS + "/detail" + rank(1)).with(toolUser))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.title").value("갤럭시 트렌드"))
        .andExpect(jsonPath("$.imageUrl").value(IMAGE_URL))
        .andExpect(jsonPath("$.categoryId").value(18))
        .andExpect(jsonPath("$.date").value(DATE.toString()))
        .andExpect(jsonPath("$.card.keyword").value("갤럭시"))
        .andExpect(jsonPath("$.card.searchVolume").value(2000))
        .andExpect(jsonPath("$.card.increasePercentage").value(1400))
        .andExpect(jsonPath("$.card.keywordSource").value("GOOGLE_TRENDS"))
        .andExpect(jsonPath("$.card.aiAnalysis.rank").value(1))
        .andExpect(jsonPath("$.card.sources[0].url").value("https://example.com/galaxy"))
        .andExpect(jsonPath("$.slides[0].heading").value("배경"))
        .andExpect(jsonPath("$.ideas[0].image_key").value("DEV_AI"))
        .andExpect(jsonPath("$.ideas[0].main_text1").value("갤럭시,"))
        .andExpect(jsonPath("$.ideas[0].picks[0]").value(1));
    mvc.perform(get(CARD_NEWS + "/detail" + rank(4)).with(toolUser))
        .andExpect(status().isNotFound());
    mvc.perform(post(CARD_NEWS).with(toolUser)).andExpect(status().isMethodNotAllowed());
  }

  @Test
  void readsLastPopularKeywords() throws Exception {
    mvc.perform(get(IDEAS + "/popular-keywords").with(toolUser))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.categories.length()").value(6))
        .andExpect(jsonPath("$.categories[0].keywords").isEmpty());
    jdbc.update(
        "INSERT INTO trend_keyword_snapshot (run_date, payload) VALUES (?, CAST(? AS jsonb))",
        DATE,
        """
        {"date":"2026-12-06","categories":[{"categoryId":18,"keywords":["갤럭시"],
        "keywordDetails":[{"keyword":"갤럭시","keywordSource":"GOOGLE_TRENDS"}]}]}
        """);

    mvc.perform(get(IDEAS + "/popular-keywords").with(toolUser))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.date").value(DATE.toString()))
        .andExpect(jsonPath("$.categories[0].categoryId").value(18))
        .andExpect(jsonPath("$.categories[0].keywords[0]").value("갤럭시"))
        .andExpect(
            jsonPath("$.categories[0].keywordDetails[0].keywordSource").value("GOOGLE_TRENDS"));
  }

  @Test
  void documentsCardNews() throws Exception {
    mvc.perform(get("/v3/api-docs"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.paths['" + CARD_NEWS + "'].get.description").isNotEmpty())
        .andExpect(jsonPath("$.paths['" + CARD_NEWS + "/detail'].get.description").isNotEmpty())
        .andExpect(jsonPath("$.paths['" + CARD_NEWS + "'].post").doesNotExist())
        .andExpect(
            jsonPath("$.paths['" + IDEAS + "/popular-keywords'].get.deprecated").value(true));
  }

  private String rank(int rank) {
    return "?categoryId=18&date=" + DATE + "&rank=" + rank;
  }

  private RequestPostProcessor user(String ideaType) {
    var command = new RegisterUserCommand("DEV_AI", ideaType, LocalTime.NOON, false);
    String userId = users.register(command).userId().toString();
    return jwt().jwt(token -> token.subject(userId));
  }

  private Card card(String idea) {
    return new Card(
        1,
        "갤럭시",
        2000L,
        300L,
        Instant.EPOCH,
        List.of(new Interest(DATE.minusDays(1), 10), new Interest(DATE, 140)),
        "배경",
        "반응",
        "불편",
        idea,
        "고객",
        List.of("기능"),
        List.of(new Citation("news", "갤럭시 소식", "발췌문", "https://example.com/galaxy", null)),
        new CardNews(
            "갤럭시 트렌드",
            List.of(new Slide("배경", "본문")),
            new CardNewsIdea(
                "갤럭시",
                "trend_general",
                "신제품 소식",
                "갤럭시,",
                "모아볼까?",
                "신제품 알림",
                "공식 소식을 모아봐요",
                "소식이 퍼지면서",
                "검색이 느는 중",
                "정보 확인부터",
                "“공식 발표는?”",
                List.of(1),
                "알림부터",
                "교체를 고민하는 사람",
                List.of(new Feature("알림", "알림 받기", null)),
                1,
                null,
                null,
                null,
                null)),
        "GOOGLE_TRENDS");
  }
}
