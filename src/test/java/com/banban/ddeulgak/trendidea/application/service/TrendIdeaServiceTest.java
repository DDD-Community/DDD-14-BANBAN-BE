package com.banban.ddeulgak.trendidea.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.banban.ddeulgak.trendidea.application.domain.TrendEvidence.Category;
import com.banban.ddeulgak.trendidea.application.domain.TrendEvidence.Source;
import com.banban.ddeulgak.trendidea.application.domain.TrendEvidence.Trend;
import com.banban.ddeulgak.trendidea.application.port.in.GenerateCardNews.CardNews;
import com.banban.ddeulgak.trendidea.application.port.in.GenerateCardNews.CardNewsIdea;
import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas.IdeaType;
import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas.Response;
import com.banban.ddeulgak.trendidea.application.port.out.NaverEvidence;
import com.banban.ddeulgak.trendidea.application.port.out.TrendIdeaAnalyzer;
import com.banban.ddeulgak.trendidea.application.port.out.TrendIdeaAnalyzer.Analysis;
import com.banban.ddeulgak.trendidea.application.port.out.TrendIdeaAnalyzer.RecentIdea;
import com.banban.ddeulgak.trendidea.application.port.out.TrendIdeaAnalyzer.Supplement;
import com.banban.ddeulgak.trendidea.application.port.out.TrendIdeaStore;
import com.banban.ddeulgak.trendidea.application.port.out.TrendingSearches;
import com.banban.ddeulgak.user.application.port.in.GetUserPreferenceUseCase;
import com.banban.ddeulgak.user.application.port.in.UserPreferenceResult;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class TrendIdeaServiceTest {
  private static final LocalDate DATE = LocalDate.of(2026, 12, 6);
  private static final Category TECH = new Category(18, "Technology");
  private static final Category GAMES = new Category(6, "Games");
  private static final Source SOURCE = new Source("news", "제목", "발췌문", "https://example.com/news");
  private final TrendingSearches serpApi = mock(TrendingSearches.class);
  private final NaverEvidence naver = mock(NaverEvidence.class);
  private final TrendIdeaAnalyzer gpt = mock(TrendIdeaAnalyzer.class);
  private final TrendIdeaStore store = mock(TrendIdeaStore.class);
  private final GetUserPreferenceUseCase preferences = mock(GetUserPreferenceUseCase.class);
  private final TrendIdeaService service =
      new TrendIdeaService(serpApi, naver, gpt, store, preferences);

  @Test
  void collectsFivePerCategoryAndStoresOnlyTheTopThreeInGptRankOrder() {
    when(store.claim(DATE)).thenReturn(true, false);
    when(serpApi.koreanTrends())
        .thenReturn(
            IntStream.rangeClosed(1, 6)
                .mapToObj(index ->
                    new Trend(
                        "키워드" + index,
                        index,
                        100,
                        Instant.EPOCH,
                        index == 6 ? List.of(TECH, GAMES) : List.of(TECH)))
                .toList());
    when(naver.sources(any())).thenReturn(List.of(SOURCE));
    when(naver.interest(any(), any())).thenReturn(Map.of());
    var recent = List.of(new RecentIdea("키워드4", "이전 아이디어", "불편", List.of("기능")));
    when(store.recentIdeas(TECH.id(), "PRACTICAL_TOOL", DATE)).thenReturn(recent);
    when(gpt.analyze(eq(TECH), any(), any(), any()))
        .thenReturn(
            List.of(analysis(1, "키워드6", 1), analysis(2, "키워드5", 1), analysis(3, "키워드3", 1)));
    when(gpt.analyze(eq(GAMES), any(), any(), any()))
        .thenReturn(
            List.of(analysis(1, "키워드6", 1), analysis(2, "키워드6", 1), analysis(3, "키워드6", 1)));

    service.collect(DATE);
    service.collect(DATE);

    verify(gpt)
        .analyze(
            eq(TECH),
            eq(IdeaType.PRACTICAL_TOOL),
            org.mockito.ArgumentMatchers.argThat(candidates ->
                candidates.stream()
                    .map(candidate -> candidate.trend().keyword())
                    .toList()
                    .equals(List.of("키워드6", "키워드5", "키워드4", "키워드3", "키워드2"))),
            eq(recent));
    verify(serpApi).koreanTrends();
    verify(naver).interest(List.of("키워드6", "키워드5", "키워드4", "키워드3", "키워드2"), DATE.minusDays(1));
    verify(naver).interest(List.of("키워드6"), DATE.minusDays(1));
    verify(naver).sources("키워드6 기술");
    verify(naver).sources("키워드6 게임");
    var snapshots = ArgumentCaptor.forClass(Response.class);
    verify(store, org.mockito.Mockito.times(6)).save(snapshots.capture());
    Response tech =
        snapshots.getAllValues().stream()
            .filter(response -> response.categoryId() == TECH.id())
            .findFirst()
            .orElseThrow();
    assertThat(tech.cards())
        .extracting(card -> card.keyword())
        .containsExactly("키워드6", "키워드5", "키워드3");
    assertThat(tech.cards().getFirst().sources().getFirst().url()).isEqualTo(SOURCE.url());
    assertThat(
            snapshots.getAllValues().stream()
                .filter(snapshot -> snapshot.categoryId() == GAMES.id()))
        .allSatisfy(snapshot -> {
          assertThat(snapshot.cards()).extracting(card -> card.rank()).containsExactly(1, 2, 3);
          assertThat(snapshot.cards())
              .allSatisfy(card -> {
                assertThat(card.keyword()).isEqualTo("키워드6");
                assertThat(card.sources())
                    .extracting(citation -> citation.url())
                    .containsExactly(SOURCE.url());
              });
        });
  }

  @Test
  void rejectsInventedSourceIdsAndContinuesWithOtherCategories() {
    when(store.claim(DATE)).thenReturn(true);
    when(serpApi.koreanTrends())
        .thenReturn(List.of(new Trend("수학자", 100, 10, Instant.EPOCH, List.of(TECH, GAMES))));
    when(naver.interest(any(), any())).thenReturn(Map.of());
    when(naver.sources("수학자 기술")).thenReturn(List.of(SOURCE));
    when(naver.sources("수학자 게임")).thenReturn(List.of(SOURCE));
    when(gpt.analyze(eq(TECH), any(), any(), any()))
        .thenReturn(List.of(analysis(1, "수학자", 2), analysis(2, "수학자", 1), analysis(3, "수학자", 1)));
    when(gpt.analyze(eq(GAMES), any(), any(), any()))
        .thenReturn(List.of(analysis(1, "수학자", 1), analysis(2, "수학자", 1), analysis(3, "수학자", 1)));

    service.collect(DATE);

    var snapshot = ArgumentCaptor.forClass(Response.class);
    verify(store, org.mockito.Mockito.times(3)).save(snapshot.capture());
    assertThat(snapshot.getAllValues()).allMatch(result -> result.categoryId() == GAMES.id());
  }

  @Test
  void skipsEvidenceAndAnalysisForUnsupportedCategories() {
    var science = new Category(15, "Science");
    when(store.claim(DATE)).thenReturn(true);
    when(serpApi.koreanTrends())
        .thenReturn(List.of(new Trend("수학자", 100, 10, Instant.EPOCH, List.of(science))));

    service.collect(DATE);

    verifyNoInteractions(gpt);
    verify(naver, org.mockito.Mockito.never()).interest(any(), any());
    verify(store, org.mockito.Mockito.never()).save(any());
  }

  @Test
  void savesWithoutCitationsWhenNoSearchResultSupportsTheAnalysis() {
    when(store.claim(DATE)).thenReturn(true);
    when(serpApi.koreanTrends())
        .thenReturn(List.of(new Trend("보그", 100, 10, Instant.EPOCH, List.of(TECH))));
    when(naver.interest(any(), any())).thenReturn(Map.of());
    when(naver.sources("보그 기술")).thenReturn(List.of(SOURCE));
    when(gpt.analyze(eq(TECH), any(), any(), any()))
        .thenReturn(
            IntStream.rangeClosed(1, 3)
                .mapToObj(rank ->
                    new Analysis(
                        rank,
                        "보그",
                        "근거 부족",
                        "근거 부족",
                        "가설",
                        "아이디어 " + rank,
                        "고객",
                        List.of("기능"),
                        List.of(),
                        null))
                .toList());

    service.collect(DATE);

    var snapshots = ArgumentCaptor.forClass(Response.class);
    verify(store, org.mockito.Mockito.times(3)).save(snapshots.capture());
    assertThat(snapshots.getAllValues())
        .allSatisfy(snapshot -> assertThat(snapshot.cards().getFirst().sources()).isEmpty());
  }

  @Test
  void mergesShoppingWithFashionAndReusesRecentKeywordsForEmptyCategories() {
    var fashion = new Category(2, "Beauty and Fashion");
    var shopping = new Category(16, "Shopping");
    when(store.claim(DATE)).thenReturn(true);
    when(serpApi.koreanTrends())
        .thenReturn(
            List.of(
                new Trend("보그", 100, 10, Instant.EPOCH, List.of(fashion, shopping)),
                new Trend("백화점", 200, 10, Instant.EPOCH, List.of(shopping))));
    when(store.recentKeywords(GAMES.id(), DATE)).thenReturn(List.of("보드게임"));
    when(naver.interest(any(), any())).thenReturn(Map.of());
    when(naver.sources(any())).thenReturn(List.of(SOURCE));
    when(gpt.analyze(eq(new Category(2, "Shopping and Fashion")), any(), any(), any()))
        .thenReturn(List.of(analysis(1, "백화점", 1), analysis(2, "보그", 1), analysis(3, "보그", 1)));
    when(gpt.analyze(eq(GAMES), any(), any(), any()))
        .thenReturn(
            List.of(analysis(1, "보드게임", 1), analysis(2, "보드게임", 1), analysis(3, "보드게임", 1)));

    service.collect(DATE);

    verify(naver).interest(List.of("백화점", "보그"), DATE.minusDays(1));
    verify(naver).sources("백화점 패션");
    verify(naver).sources("보그 패션");
    verify(naver).interest(List.of("보드게임"), DATE.minusDays(1));
    var snapshots = ArgumentCaptor.forClass(Response.class);
    verify(store, org.mockito.Mockito.times(6)).save(snapshots.capture());
    assertThat(
            snapshots.getAllValues().stream()
                .filter(snapshot -> snapshot.categoryId() == GAMES.id()))
        .allSatisfy(snapshot ->
            assertThat(snapshot.cards())
                .allSatisfy(card -> {
                  assertThat(card.keyword()).isEqualTo("보드게임");
                  assertThat(card.searchVolume()).isNull();
                  assertThat(card.increasePercentage()).isNull();
                  assertThat(card.startedAt()).isNull();
                }));
  }

  @Test
  void readsStoredResultsWithoutCallingExternalApis() {
    Response stored = new Response(TECH.id(), TECH.name(), DATE, List.of());
    UUID userId = UUID.randomUUID();
    when(preferences.get(userId))
        .thenReturn(new UserPreferenceResult("DEV_AI", "PRACTICAL_TOOL", null, false));
    when(store.latest(TECH.id(), "PRACTICAL_TOOL")).thenReturn(Optional.of(stored));

    assertThat(service.latest(userId, TECH.id())).isEqualTo(stored);
    verifyNoInteractions(serpApi, naver, gpt);
  }

  @Test
  void rejectsAPickAbsentFromTheCollectedSources() {
    when(store.claim(DATE)).thenReturn(true);
    when(serpApi.koreanTrends())
        .thenReturn(List.of(new Trend("보그", 100, 10, Instant.EPOCH, List.of(TECH))));
    when(naver.interest(any(), any())).thenReturn(Map.of());
    when(naver.sources("보그 기술")).thenReturn(List.of(SOURCE));
    var idea = mock(CardNewsIdea.class);
    when(idea.keyword()).thenReturn("보그");
    when(idea.picks()).thenReturn(List.of(1, 2, 3));
    when(gpt.analyze(eq(TECH), any(), any(), any()))
        .thenReturn(
            List.of(
                new Analysis(
                    1,
                    "보그",
                    "배경",
                    "반응",
                    "불편",
                    "아이디어 1",
                    "고객",
                    List.of("기능"),
                    List.of(1),
                    new CardNews("제목", List.of(), idea)),
                analysis(2, "보그", 1),
                analysis(3, "보그", 1)));

    service.collect(DATE);

    verify(store, org.mockito.Mockito.never()).save(any());
  }

  @Test
  void savesAllEighteenCombinationsWhenSerpApiAndOpenAiFailAndEachCategoryHasHistory() {
    when(store.claim(DATE)).thenReturn(true);
    when(serpApi.koreanTrends()).thenThrow(new IllegalStateException("SerpApi unavailable"));
    when(store.recentKeywords(org.mockito.ArgumentMatchers.anyInt(), eq(DATE)))
        .thenReturn(List.of("과거 키워드"));
    when(naver.interest(any(), any())).thenReturn(Map.of());
    when(naver.sources(org.mockito.ArgumentMatchers.startsWith("과거 키워드 "))).thenReturn(List.of());
    when(gpt.analyze(any(), any(), any(), any()))
        .thenThrow(new IllegalStateException("OpenAI unavailable"));

    service.collect(DATE);

    var snapshot = ArgumentCaptor.forClass(Response.class);
    verify(store, org.mockito.Mockito.times(18)).save(snapshot.capture());
    assertThat(snapshot.getAllValues())
        .extracting(result -> result.categoryId() + ":" + result.ideaType())
        .doesNotHaveDuplicates();
    assertThat(snapshot.getAllValues())
        .allSatisfy(result -> {
          assertThat(result.date()).isEqualTo(DATE);
          assertThat(result.cards()).extracting(card -> card.rank()).containsExactly(1, 2, 3);
          assertThat(result.cards()).extracting(card -> card.idea()).doesNotHaveDuplicates();
          assertThat(result.cards())
              .allSatisfy(card -> {
                assertThat(card.keyword()).isEqualTo("과거 키워드");
                assertThat(card.sources()).isEmpty();
                assertThat(card.cardNews().idea().picks()).isEmpty();
              });
        });
  }

  @Test
  void supplementsTwoShoppingCandidatesWithOneKeywordFromNaverTitles() {
    var shopping = new Category(2, "Beauty and Fashion");
    when(store.claim(DATE)).thenReturn(true);
    when(serpApi.koreanTrends())
        .thenReturn(
            List.of(
                new Trend("백화점", 200, 10, Instant.EPOCH, List.of(shopping)),
                new Trend("보그", 100, 10, Instant.EPOCH, List.of(shopping))));
    when(naver.interest(any(), any())).thenReturn(Map.of());
    when(naver.sources(any()))
        .thenReturn(
            List.of(new Source("news", "올리브영 뷰티 팝업", "신제품 소개", "https://example.com/pop-up")));
    when(naver.supplementSources("패션 신상품"))
        .thenReturn(
            List.of(new Source("news", "올리브영 뷰티 팝업", "신제품 소개", "https://example.com/pop-up")));
    when(gpt.selectSupplementKeywords(
            new Category(2, "Shopping and Fashion"),
            List.of("올리브영 뷰티 팝업"),
            List.of("백화점", "보그"),
            1))
        .thenReturn(List.of(new Supplement("올리브영", List.of(1))));
    when(gpt.analyze(any(), any(), any(), any()))
        .thenReturn(List.of(analysis(1, "백화점", 1), analysis(2, "보그", 1), analysis(3, "올리브영", 1)));

    service.collect(DATE);

    verify(naver).supplementSources("패션 신상품");
    verify(naver).supplementSources("뷰티 신제품");
    verify(naver).supplementSources("브랜드 팝업");
    verify(gpt)
        .selectSupplementKeywords(
            new Category(2, "Shopping and Fashion"),
            List.of("올리브영 뷰티 팝업"),
            List.of("백화점", "보그"),
            1);
    var snapshot = ArgumentCaptor.forClass(Response.class);
    verify(store, org.mockito.Mockito.times(3)).save(snapshot.capture());
    assertThat(snapshot.getAllValues())
        .allSatisfy(result -> {
          var supplemental = result.cards().get(2);
          assertThat(supplemental.keyword()).isEqualTo("올리브영");
          assertThat(supplemental.searchVolume()).isNull();
          assertThat(supplemental.increasePercentage()).isNull();
        });
  }

  private Analysis analysis(int rank, String keyword, int sourceId) {
    return new Analysis(
        rank,
        keyword,
        "배경",
        "반응",
        "불편",
        "아이디어 " + rank,
        "고객",
        List.of("기능"),
        List.of(sourceId),
        null);
  }
}
