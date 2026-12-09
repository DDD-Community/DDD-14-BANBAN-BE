package com.banban.ddeulgak.trendidea;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.banban.ddeulgak.IntegrationTest;
import com.banban.ddeulgak.trendidea.application.domain.TrendEvidence.Category;
import com.banban.ddeulgak.trendidea.application.domain.TrendEvidence.Interest;
import com.banban.ddeulgak.trendidea.application.domain.TrendEvidence.Source;
import com.banban.ddeulgak.trendidea.application.domain.TrendEvidence.Trend;
import com.banban.ddeulgak.trendidea.application.port.in.CollectTrendIdeas;
import com.banban.ddeulgak.trendidea.application.port.out.NaverEvidence;
import com.banban.ddeulgak.trendidea.application.port.out.TrendIdeaAnalyzer;
import com.banban.ddeulgak.trendidea.application.port.out.TrendIdeaAnalyzer.Analysis;
import com.banban.ddeulgak.trendidea.application.port.out.TrendingSearches;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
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

  @Test
  void readsLatestPostgresSnapshotEvenWhenTheNextAnalysisFails() throws Exception {
    LocalDate date = LocalDate.of(2026, 12, 6);
    when(serpApi.koreanTrends())
        .thenReturn(
            List.of(
                new Trend(
                    "갤럭시", 2000, 300, Instant.EPOCH, List.of(new Category(18, "Technology")))));
    when(naver.interest(any(), any()))
        .thenReturn(Map.of("갤럭시", List.of(new Interest(date.minusDays(1), 100))));
    when(naver.sources("갤럭시"))
        .thenReturn(List.of(new Source("news", "갤럭시 소식", "발췌문", "https://example.com/galaxy")));
    when(gpt.analyze(any(), any()))
        .thenReturn(
            List.of(
                new Analysis(1, "갤럭시", "배경", "반응", "불편", "아이디어", "고객", List.of("기능"), List.of(1))),
            List.of());

    collector.collect(date);
    collector.collect(date.plusDays(1));
    clearInvocations(serpApi, naver, gpt);

    mvc.perform(get("/api/v1/trend-ideas").param("categoryId", "18").with(jwt()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.date").value("2026-12-06"))
        .andExpect(jsonPath("$.cards[0].keyword").value("갤럭시"))
        .andExpect(jsonPath("$.cards[0].aiAnalysis.rank").value(1))
        .andExpect(jsonPath("$.cards[0].aiAnalysis.idea").value("아이디어"))
        .andExpect(jsonPath("$.cards[0].rank").doesNotExist())
        .andExpect(jsonPath("$.cards[0].sources[0].url").value("https://example.com/galaxy"));
    mvc.perform(get("/api/v1/trend-ideas").param("categoryId", "999").with(jwt()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.cards").isEmpty());
    verifyNoInteractions(serpApi, naver, gpt);
  }
}
