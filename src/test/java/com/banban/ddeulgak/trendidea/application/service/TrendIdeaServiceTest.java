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
import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas.PopularKeywords;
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
  void excludesUnsupportedScriptsBeforeSavingPopularKeywordsAndCollectingEvidence() {
    when(store.claim(DATE)).thenReturn(true);
    when(serpApi.koreanTrends())
        .thenReturn(
            List.of("ตรวจหวย", "real ávila พบ เรอัลมาดริด", "任天堂", "Steam 할인", "FC 26").stream()
                .map(keyword -> new Trend(keyword, 100, 10, Instant.EPOCH, List.of(GAMES)))
                .toList());
    select(GAMES, "FC 26", "Steam 할인", "게임 패치");

    service.collect(DATE);

    verify(gpt).selectSupplementKeywords(eq(GAMES), any(), eq(List.of("FC 26", "Steam 할인")), eq(5));
    var snapshot = ArgumentCaptor.forClass(PopularKeywords.class);
    verify(store).savePopularKeywords(snapshot.capture());
    assertThat(snapshot.getValue().categories())
        .filteredOn(group -> group.categoryId() == GAMES.id())
        .singleElement()
        .satisfies(
            group -> assertThat(group.keywords()).containsExactly("FC 26", "Steam 할인", "게임 패치"));
    verify(naver).interest(List.of("FC 26", "Steam 할인", "게임 패치"), DATE.minusDays(1));
  }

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
    select(TECH, "키워드6", "키워드5", "키워드3");
    select(GAMES, "키워드6", "게임 패치", "게임 대회");
    var recent = List.of(new RecentIdea("키워드4", "이전 아이디어", "불편"));
    when(store.recentIdeas(TECH.id(), "PRACTICAL_TOOL", DATE)).thenReturn(recent);
    when(gpt.analyze(eq(TECH), any(), any(), any()))
        .thenReturn(
            List.of(analysis(1, "키워드6", 1), analysis(2, "키워드5", 1), analysis(3, "키워드3", 1)));
    when(gpt.analyze(eq(GAMES), any(), any(), any()))
        .thenReturn(
            List.of(analysis(1, "키워드6", 1), analysis(2, "게임 패치", 1), analysis(3, "게임 대회", 1)));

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
                    .equals(List.of("키워드6", "키워드5", "키워드3"))),
            eq(recent));
    verify(serpApi).koreanTrends();
    verify(naver).interest(List.of("키워드6", "키워드5", "키워드3"), DATE.minusDays(1));
    verify(naver).interest(List.of("키워드6", "게임 패치", "게임 대회"), DATE.minusDays(1));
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
          assertThat(snapshot.cards())
              .extracting(card -> card.keyword())
              .containsExactly("키워드6", "게임 패치", "게임 대회");
        });
  }

  @Test
  void rejectsInventedSourceIdsAndContinuesWithOtherCategories() {
    when(store.claim(DATE)).thenReturn(true);
    when(serpApi.koreanTrends())
        .thenReturn(List.of(new Trend("수학자", 100, 10, Instant.EPOCH, List.of(TECH, GAMES))));
    when(naver.interest(any(), any())).thenReturn(Map.of());
    select(TECH, "수학자", "게임 패치", "게임 대회");
    select(GAMES, "수학자", "게임 패치", "게임 대회");
    when(naver.sources("수학자 기술")).thenReturn(List.of(SOURCE));
    when(naver.sources("수학자 게임")).thenReturn(List.of(SOURCE));
    when(gpt.analyze(eq(TECH), any(), any(), any()))
        .thenReturn(
            List.of(analysis(1, "수학자", 2), analysis(2, "게임 패치", 1), analysis(3, "게임 대회", 1)));
    when(gpt.analyze(eq(GAMES), any(), any(), any()))
        .thenReturn(
            List.of(analysis(1, "수학자", 1), analysis(2, "게임 패치", 1), analysis(3, "게임 대회", 1)));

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

    verify(gpt, org.mockito.Mockito.never()).analyze(any(), any(), any(), any());
    verify(naver, org.mockito.Mockito.never()).interest(any(), any());
    verify(store, org.mockito.Mockito.never()).save(any());
  }

  @Test
  void savesWithoutCitationsWhenNoSearchResultSupportsTheAnalysis() {
    when(store.claim(DATE)).thenReturn(true);
    when(serpApi.koreanTrends())
        .thenReturn(List.of(new Trend("보그", 100, 10, Instant.EPOCH, List.of(TECH))));
    when(naver.interest(any(), any())).thenReturn(Map.of());
    select(TECH, "보그", "게임 패치", "게임 대회");
    when(naver.sources("보그 기술")).thenReturn(List.of(SOURCE));
    when(gpt.analyze(eq(TECH), any(), any(), any()))
        .thenReturn(
            IntStream.rangeClosed(1, 3)
                .mapToObj(rank ->
                    new Analysis(
                        rank,
                        List.of("보그", "게임 패치", "게임 대회").get(rank - 1),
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
    when(naver.sources(any())).thenReturn(List.of(SOURCE));
    var category = new Category(2, "Shopping and Fashion");
    select(category, "백화점", "보그", "올리브영");
    when(gpt.analyze(eq(category), any(), any(), any()))
        .thenReturn(List.of(analysis(1, "백화점", 1), analysis(2, "보그", 1), analysis(3, "올리브영", 1)));

    service.collect(DATE);

    verify(naver).interest(List.of("백화점", "보그", "올리브영"), DATE.minusDays(1));
    verify(naver).sources("백화점 패션");
    verify(naver).sources("보그 패션");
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
    select(TECH, "보그", "게임 패치", "게임 대회");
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
                analysis(2, "게임 패치", 1),
                analysis(3, "게임 대회", 1)));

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

    when(store.recentKeywords(GAMES.id(), DATE)).thenReturn(List.of("과거 키워드", "보드게임", "게임 행사"));

    service.collect(DATE);

    var popular = ArgumentCaptor.forClass(PopularKeywords.class);
    var order = org.mockito.Mockito.inOrder(store);
    order.verify(store).savePopularKeywords(popular.capture());
    order.verify(store, org.mockito.Mockito.atLeastOnce()).save(any());
    assertThat(popular.getValue().categories())
        .filteredOn(group -> group.categoryId() == GAMES.id())
        .singleElement()
        .satisfies(group -> {
          assertThat(group.keywords()).containsExactly("과거 키워드", "보드게임", "게임 행사");
          assertThat(group.keywordDetails())
              .allMatch(detail -> detail.keywordSource().equals("HISTORICAL"));
        });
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
                assertThat(card.keyword()).isIn("과거 키워드", "보드게임", "게임 행사");
                assertThat(card.sources()).isEmpty();
                assertThat(card.cardNews().idea().picks()).isEmpty();
              });
        });
  }

  @Test
  void reviewsFullSerpApiListAndReplacesTwoUnrelatedShoppingKeywords() {
    var shopping = new Category(2, "Shopping and Fashion");
    when(store.claim(DATE)).thenReturn(true);
    when(serpApi.koreanTrends())
        .thenReturn(
            List.of("세탁기", "복권", "백화점").stream()
                .map(keyword -> new Trend(keyword, 100, 10, Instant.EPOCH, List.of(shopping)))
                .toList());
    when(naver.supplementSources(org.mockito.ArgumentMatchers.anyString()))
        .thenReturn(List.of(SOURCE));
    when(gpt.selectSupplementKeywords(any(), any(), any(), eq(5)))
        .thenReturn(
            IntStream.rangeClosed(1, 5)
                .mapToObj(i -> new Supplement("후보" + i, List.of(1)))
                .toList());
    when(naver.supplementSources("뷰티 신제품")).thenReturn(List.of());
    when(naver.supplementSources("브랜드 팝업")).thenReturn(List.of());
    var titles = List.of("올리브영 팝업", "패션위크 참가 후기");
    when(naver.supplementSources("패션 신상품"))
        .thenReturn(
            List.of(
                new Source("news", titles.get(0), "소개", "https://example.com/pop-up"),
                new Source("blog", titles.get(1), "후기", "https://example.com/fashion")));
    when(naver.sources(any())).thenReturn(List.of(SOURCE));
    when(gpt.selectSupplementKeywords(shopping, titles, List.of("백화점", "복권", "세탁기"), 5))
        .thenReturn(
            List.of(
                new Supplement("백화점", List.of()),
                new Supplement("올리브영", List.of(1)),
                new Supplement("패션위크", List.of(2))));
    var additional = List.of("리페라 신제품", "코링코 신상품");
    when(naver.supplementSources("패션 신상품", 21))
        .thenReturn(
            List.of(
                new Source("news", additional.get(0), "소개", "https://example.com/lipera"),
                new Source("blog", additional.get(1), "후기", "https://example.com/coringco")));
    when(gpt.selectSupplementKeywords(shopping, additional, List.of("복권", "세탁기"), 2))
        .thenReturn(List.of(new Supplement("리페라", List.of(1)), new Supplement("코링코", List.of(2))));
    when(gpt.analyze(eq(shopping), any(), any(), any()))
        .thenReturn(List.of(analysis(1, "백화점", 1), analysis(2, "올리브영", 1), analysis(3, "패션위크", 1)));

    service.collect(DATE);

    verify(naver).supplementSources("뷰티 신제품");
    verify(naver).supplementSources("브랜드 팝업");
    verify(naver, org.mockito.Mockito.never()).sources("복권 패션");
    verify(naver, org.mockito.Mockito.never()).sources("세탁기 패션");
    var popular = ArgumentCaptor.forClass(PopularKeywords.class);
    verify(store).savePopularKeywords(popular.capture());
    assertThat(popular.getValue().categories())
        .filteredOn(group -> group.categoryId() == shopping.id())
        .singleElement()
        .satisfies(group ->
            assertThat(group.keywords()).containsExactly("백화점", "올리브영", "패션위크", "리페라", "코링코"));
    verify(naver, org.mockito.Mockito.never()).sources("리페라 패션");
    verify(naver, org.mockito.Mockito.never()).sources("코링코 패션");
    verify(naver).interest(List.of("백화점", "올리브영", "패션위크"), DATE.minusDays(1));
    var snapshot = ArgumentCaptor.forClass(Response.class);
    verify(store, org.mockito.Mockito.times(3)).save(snapshot.capture());
    assertThat(snapshot.getAllValues())
        .allSatisfy(result -> {
          assertThat(result.cards())
              .extracting(card -> card.keyword())
              .containsExactly("백화점", "올리브영", "패션위크");
          assertThat(result.cards().get(1).searchVolume()).isNull();
          assertThat(result.cards().get(1).sources())
              .extracting(citation -> citation.url())
              .containsExactly("https://example.com/pop-up");
        });
  }

  private void select(Category category, String first, String second, String third) {
    when(naver.supplementSources(org.mockito.ArgumentMatchers.anyString()))
        .thenReturn(List.of(new Source("news", "신규 콘텐츠", "소개", "https://example.com/supplement")));
    when(gpt.selectSupplementKeywords(eq(category), any(), any(), eq(5)))
        .thenReturn(
            List.of(
                new Supplement(first, List.of()),
                new Supplement(second, List.of(1)),
                new Supplement(third, List.of(1))));
  }

  @Test
  void retriesCardAnalysisOnceAndUsesTheSuccessfulResponse() {
    when(store.claim(DATE)).thenReturn(true);
    when(serpApi.koreanTrends())
        .thenReturn(List.of(new Trend("키워드1", 100, 10, Instant.EPOCH, List.of(TECH))));
    select(TECH, "키워드1", "키워드2", "키워드3");
    when(naver.sources(any())).thenReturn(List.of(SOURCE));
    when(gpt.analyze(eq(TECH), eq(IdeaType.MONETIZATION), any(), any()))
        .thenThrow(new IllegalStateException("finish_reason=length"))
        .thenReturn(
            List.of(analysis(1, "키워드1", 1), analysis(2, "키워드2", 1), analysis(3, "키워드3", 1)));

    service.collect(DATE);

    verify(gpt, org.mockito.Mockito.times(2))
        .analyze(eq(TECH), eq(IdeaType.MONETIZATION), any(), any());
    verify(naver).sources("키워드1 기술");
    verify(store, org.mockito.Mockito.never()).previousCards(TECH.id(), "MONETIZATION", DATE);
    var snapshot = ArgumentCaptor.forClass(Response.class);
    verify(store).save(snapshot.capture());
    assertThat(snapshot.getValue().ideaType()).isEqualTo("MONETIZATION");
    assertThat(snapshot.getValue().cards()).hasSize(3);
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
