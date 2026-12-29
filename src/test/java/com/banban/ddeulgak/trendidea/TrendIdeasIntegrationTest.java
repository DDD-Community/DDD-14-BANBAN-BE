package com.banban.ddeulgak.trendidea;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.banban.ddeulgak.IntegrationTest;
import com.banban.ddeulgak.trendidea.application.domain.TrendEvidence.Category;
import com.banban.ddeulgak.trendidea.application.domain.TrendEvidence.Interest;
import com.banban.ddeulgak.trendidea.application.domain.TrendEvidence.Source;
import com.banban.ddeulgak.trendidea.application.domain.TrendEvidence.Trend;
import com.banban.ddeulgak.trendidea.application.port.in.CollectTrendIdeas;
import com.banban.ddeulgak.trendidea.application.port.in.GenerateCardNews.CardNews;
import com.banban.ddeulgak.trendidea.application.port.in.GenerateCardNews.CardNewsIdea;
import com.banban.ddeulgak.trendidea.application.port.in.GenerateCardNews.Feature;
import com.banban.ddeulgak.trendidea.application.port.in.GenerateCardNews.Slide;
import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas.IdeaType;
import com.banban.ddeulgak.trendidea.application.port.out.NaverEvidence;
import com.banban.ddeulgak.trendidea.application.port.out.TrendIdeaAnalyzer;
import com.banban.ddeulgak.trendidea.application.port.out.TrendIdeaAnalyzer.Analysis;
import com.banban.ddeulgak.trendidea.application.port.out.TrendIdeaAnalyzer.Supplement;
import com.banban.ddeulgak.trendidea.application.port.out.TrendingSearches;
import com.banban.ddeulgak.user.application.port.in.RegisterUserCommand;
import com.banban.ddeulgak.user.application.port.in.RegisterUserUseCase;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@IntegrationTest
class TrendIdeasIntegrationTest {
  @Autowired MockMvc mvc;
  @Autowired CollectTrendIdeas collector;

  @MockitoBean TrendingSearches serpApi;
  @MockitoBean NaverEvidence naver;
  @MockitoBean TrendIdeaAnalyzer gpt;
  @Autowired RegisterUserUseCase users;

  @Test
  void savesAndReadsTodaySnapshotWhenTheNextAnalysisFails() throws Exception {
    LocalDate date = LocalDate.of(2026, 12, 6);
    when(serpApi.koreanTrends())
        .thenReturn(
            List.of(
                new Trend(
                    "갤럭시", 2000, 300, Instant.EPOCH, List.of(new Category(18, "Technology")))));
    when(naver.interest(any(), any()))
        .thenReturn(
            Map.of(
                "갤럭시",
                List.of(
                    new Interest(date.minusDays(5), 0),
                    new Interest(date.minusDays(4), 70),
                    new Interest(date.minusDays(3), 80),
                    new Interest(date.minusDays(2), 140),
                    new Interest(date.minusDays(1), 10),
                    new Interest(date, 0))));
    when(naver.sources("갤럭시 기술"))
        .thenReturn(
            List.of(
                new Source("news", "갤럭시 소식", "발췌문", "https://example.com/galaxy"),
                new Source("blog", "갤럭시 반응", "반응", "https://example.com/reaction"),
                new Source("cafearticle", "갤럭시 후기", "후기", "https://example.com/review")));
    when(naver.supplementSources(org.mockito.ArgumentMatchers.anyString()))
        .thenReturn(List.of(new Source("news", "신제품 소식", "기사", "https://example.com/news")));
    when(gpt.selectSupplementKeywords(any(), any(), any(), eq(5)))
        .thenReturn(
            List.of(
                new Supplement("후보1", List.of(1)),
                new Supplement("후보2", List.of(1)),
                new Supplement("후보3", List.of(1)),
                new Supplement("후보4", List.of(1)),
                new Supplement("후보5", List.of(1))));
    when(naver.supplementSources("AI 도구"))
        .thenReturn(
            List.of(
                new Source("news", "갤럭시 발표 및 AI 도구 테스트", "기사", "https://example.com/supplement")));
    when(gpt.selectSupplementKeywords(eq(new Category(18, "Technology")), any(), any(), eq(5)))
        .thenAnswer(invocation -> {
          List<String> existing = invocation.getArgument(2);
          return List.of(
              new Supplement("갤럭시", existing.isEmpty() ? List.of(1) : List.of()),
              new Supplement("발표", List.of(1)),
              new Supplement("AI 도구", List.of(1)),
              new Supplement("신제품", List.of(1)),
              new Supplement("테스트", List.of(1)));
        });
    UUID toolUser =
        users
            .register(new RegisterUserCommand("DEV_AI", "PRACTICAL_TOOL", LocalTime.NOON, false))
            .userId();
    UUID memeUser =
        users
            .register(new RegisterUserCommand("DEV_AI", "MEME_TREND", LocalTime.NOON, false))
            .userId();
    when(gpt.analyze(any(), eq(IdeaType.MEME_TREND), any(), any()))
        .thenReturn(
            List.of(
                new Analysis(
                    1, "갤럭시", "배경", "반응", "불편", "갤럭시 밈 만들기", "고객", List.of("공유"), List.of(1), null),
                extraCard(2, "밈 편집기"),
                extraCard(3, "밈 공유함")),
            List.of());
    when(gpt.analyze(any(), eq(IdeaType.PRACTICAL_TOOL), any(), any()))
        .thenReturn(
            List.of(
                new Analysis(
                    1,
                    "갤럭시",
                    "배경",
                    "반응",
                    "불편",
                    "아이디어",
                    "고객",
                    List.of("기능"),
                    List.of(1),
                    new CardNews(
                        "갤럭시 트렌드",
                        List.of(
                            new Slide("배경", "본문"), new Slide("문제", "본문"), new Slide("아이디어", "본문")),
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
                            List.of(2, 1, 3),
                            "알림부터",
                            "교체를 고민하는 사람",
                            List.of(
                                new Feature("알림", "알림 받기"),
                                new Feature("비교", "출처 비교"),
                                new Feature("모아보기", "발표 모아보기")),
                            1,
                            null,
                            null,
                            null,
                            null))),
                extraCard(2, "발표 알림"),
                extraCard(3, "가격 이력")),
            List.of());

    when(gpt.analyze(any(), eq(IdeaType.MONETIZATION), any(), any())).thenReturn(List.of());
    collector.collect(date);
    collector.collect(date.plusDays(1));
    clearInvocations(serpApi, naver, gpt);

    mvc.perform(
            get("/api/v1/trend-ideas")
                .param("categoryId", "18")
                .with(jwt().jwt(token -> token.subject(toolUser.toString()))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.date").value(date.plusDays(1).toString()))
        .andExpect(jsonPath("$.cards[0].keyword").value("갤럭시"))
        .andExpect(jsonPath("$.cards[0].aiAnalysis.rank").value(1))
        .andExpect(jsonPath("$.cards[0].aiAnalysis.idea").value("아이디어"))
        .andExpect(jsonPath("$.cards[0].increasePercentage").value(1400))
        .andExpect(jsonPath("$.cards[0].rank").doesNotExist())
        .andExpect(jsonPath("$.cards[0].sources[0].url").value("https://example.com/galaxy"));
    mvc.perform(
            get("/api/v1/trend-ideas")
                .param("categoryId", "18")
                .with(jwt().jwt(token -> token.subject(memeUser.toString()))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.date").value(date.plusDays(1).toString()))
        .andExpect(jsonPath("$.cards.length()").value(3))
        .andExpect(jsonPath("$.cards[0].aiAnalysis.idea").value("짤 문구 만들기"));
    mvc.perform(
            get("/api/v1/trend-ideas/card-news/detail")
                .param("categoryId", "18")
                .param("date", date.toString())
                .param("rank", "1")
                .with(jwt().jwt(token -> token.subject(memeUser.toString()))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.card.aiAnalysis.idea").value("갤럭시 밈 만들기"));
    mvc.perform(
            get("/api/v1/trend-ideas")
                .param("categoryId", "999")
                .with(jwt().jwt(token -> token.subject(toolUser.toString()))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.cards").isEmpty());
    String imageUrl =
        "https://drive.google.com/file/d/1E5ctxoV8W7rkKPeB8_-yucN5KZGK8ITh/view?usp=drive_link";
    String cardNewsPath = "/api/v1/trend-ideas/card-news";
    mvc.perform(post(cardNewsPath).with(jwt().jwt(token -> token.subject(toolUser.toString()))))
        .andExpect(status().isMethodNotAllowed());
    mvc.perform(
            get(cardNewsPath + "/detail")
                .param("categoryId", "18")
                .param("date", date.toString())
                .param("rank", "4")
                .with(jwt().jwt(token -> token.subject(toolUser.toString()))))
        .andExpect(status().isNotFound());
    mvc.perform(
            get(cardNewsPath + "/detail")
                .param("categoryId", "18")
                .param("date", date.toString())
                .param("rank", "1")
                .with(jwt().jwt(token -> token.subject(toolUser.toString()))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.title").value("갤럭시 트렌드"))
        .andExpect(jsonPath("$.imageUrl").value(imageUrl))
        .andExpect(jsonPath("$.categoryId").value(18))
        .andExpect(jsonPath("$.date").value("2026-12-06"))
        .andExpect(jsonPath("$.card.keyword").value("갤럭시"))
        .andExpect(jsonPath("$.card.searchVolume").value(2000))
        .andExpect(jsonPath("$.card.increasePercentage").value(1400))
        .andExpect(jsonPath("$.card.keywordSource").value("GOOGLE_TRENDS"))
        .andExpect(jsonPath("$.card.aiAnalysis.rank").value(1))
        .andExpect(jsonPath("$.card.sources[0].url").value("https://example.com/galaxy"))
        .andExpect(jsonPath("$.slides[2].heading").value("아이디어"))
        .andExpect(jsonPath("$.ideas[0].image_key").value("DEV_AI"))
        .andExpect(jsonPath("$.ideas[0].main_text1").value("갤럭시,"))
        .andExpect(jsonPath("$.ideas[0].picks.length()").value(3))
        .andExpect(jsonPath("$.ideas[0].picks[0]").value(2))
        .andExpect(jsonPath("$.card.sources[1].url").value("https://example.com/reaction"));
    mvc.perform(
            get(cardNewsPath)
                .param("categoryId", "18")
                .with(jwt().jwt(token -> token.subject(toolUser.toString()))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.cards.length()").value(3))
        .andExpect(jsonPath("$.cards[0].rank").value(1))
        .andExpect(jsonPath("$.cards[0].imageKey").value("DEV_AI"))
        .andExpect(jsonPath("$.cards[0].keywordSource").value("HISTORICAL"))
        .andExpect(jsonPath("$.cards[0].imageUrl").value(imageUrl));
    mvc.perform(
            get("/api/v1/trend-ideas/popular-keywords")
                .with(jwt().jwt(token -> token.subject(toolUser.toString()))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.date").value(date.plusDays(1).toString()))
        .andExpect(jsonPath("$.categories.length()").value(6))
        .andExpect(jsonPath("$.categories[0].categoryId").value(18))
        .andExpect(jsonPath("$.categories[0].keywords[0]").value("갤럭시"))
        .andExpect(
            jsonPath("$.categories[0].keywordDetails[0].keywordSource").value("GOOGLE_TRENDS"))
        .andExpect(
            jsonPath("$.categories[0].keywordDetails[1].keywordSource").value("LLM_SUGGESTED"))
        .andExpect(jsonPath("$.categories[1].keywords.length()").value(5));
    mvc.perform(get("/v3/api-docs"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.paths['" + cardNewsPath + "'].get.description").isNotEmpty())
        .andExpect(jsonPath("$.paths['" + cardNewsPath + "/detail'].get.description").isNotEmpty())
        .andExpect(jsonPath("$.paths['" + cardNewsPath + "'].post").doesNotExist());
    verifyNoInteractions(serpApi, naver, gpt);

    LocalDate fallbackDate = date.plusDays(2);
    when(serpApi.koreanTrends()).thenReturn(List.of());
    when(gpt.analyze(any(), eq(IdeaType.PRACTICAL_TOOL), any(), any()))
        .thenReturn(List.of(extraCard(1, "발표 달력"), extraCard(2, "가격 비교"), extraCard(3, "기능 비교")));
    collector.collect(fallbackDate);

    mvc.perform(
            get("/api/v1/trend-ideas")
                .param("categoryId", "18")
                .with(jwt().jwt(token -> token.subject(toolUser.toString()))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.date").value(fallbackDate.toString()))
        .andExpect(jsonPath("$.cards.length()").value(3))
        .andExpect(jsonPath("$.cards[0].keyword").value("갤럭시"))
        .andExpect(jsonPath("$.cards[0].searchVolume").doesNotExist());
    mvc.perform(
            get("/api/v1/trend-ideas/popular-keywords")
                .with(jwt().jwt(token -> token.subject(toolUser.toString()))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.categories[0].keywords.length()").value(5))
        .andExpect(jsonPath("$.categories[0].keywords[0]").value("갤럭시"))
        .andExpect(jsonPath("$.categories[0].keywords[1]").value("발표"))
        .andExpect(jsonPath("$.categories[0].keywords[2]").value("AI 도구"));
  }

  private Analysis extraCard(int rank, String idea) {
    return new Analysis(
        rank,
        List.of("갤럭시", "발표", "AI 도구").get(rank - 1),
        "배경",
        "반응",
        "불편",
        idea,
        "고객",
        List.of("기능"),
        List.of(1),
        null);
  }
}
