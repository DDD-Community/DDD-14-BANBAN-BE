package com.banban.ddeulgak.trendidea.application.service;

import com.banban.ddeulgak.trendidea.application.domain.TrendCategory;
import com.banban.ddeulgak.trendidea.application.domain.TrendEvidence;
import com.banban.ddeulgak.trendidea.application.domain.TrendEvidence.Category;
import com.banban.ddeulgak.trendidea.application.domain.TrendEvidence.Source;
import com.banban.ddeulgak.trendidea.application.domain.TrendEvidence.Trend;
import com.banban.ddeulgak.trendidea.application.port.in.CollectTrendIdeas;
import com.banban.ddeulgak.trendidea.application.port.in.GenerateCardNews.CardNews;
import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas;
import com.banban.ddeulgak.trendidea.application.port.out.NaverEvidence;
import com.banban.ddeulgak.trendidea.application.port.out.TrendIdeaAnalyzer;
import com.banban.ddeulgak.trendidea.application.port.out.TrendIdeaAnalyzer.Analysis;
import com.banban.ddeulgak.trendidea.application.port.out.TrendIdeaAnalyzer.RecentIdea;
import com.banban.ddeulgak.trendidea.application.port.out.TrendIdeaStore;
import com.banban.ddeulgak.trendidea.application.port.out.TrendingSearches;
import com.banban.ddeulgak.user.application.port.in.GetUserPreferenceUseCase;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
class TrendIdeaService implements CollectTrendIdeas, TrendIdeas {
  private static final Logger log = LoggerFactory.getLogger(TrendIdeaService.class);
  private static final List<Integer> SUPPORTED_CATEGORY_IDS = TrendCategory.ids();
  private static final int KEYWORD_SELECTION_COUNT = 5;
  private static final Pattern SUPPORTED_KEYWORD_SCRIPTS =
      Pattern.compile("[\\p{IsHangul}\\p{IsLatin}\\p{IsCommon}\\p{IsInherited}]+");
  private static final Comparator<Trend> PRIORITY =
      Comparator.comparingLong(Trend::searchVolume)
          .thenComparingLong(Trend::increasePercentage)
          .thenComparing(Trend::startedAt)
          .reversed()
          .thenComparing(Trend::keyword);

  private final TrendingSearches trending;
  private final NaverEvidence naver;
  private final TrendIdeaAnalyzer analyzer;
  private final TrendIdeaStore store;
  private final GetUserPreferenceUseCase preferences;

  TrendIdeaService(
      TrendingSearches trending,
      NaverEvidence naver,
      TrendIdeaAnalyzer analyzer,
      TrendIdeaStore store,
      GetUserPreferenceUseCase preferences) {
    this.trending = trending;
    this.naver = naver;
    this.analyzer = analyzer;
    this.store = store;
    this.preferences = preferences;
  }

  @Override
  public Response latest(UUID userId, int categoryId) {
    return store
        .latest(categoryId, preferences.get(userId).ideaType())
        .orElseGet(() -> new Response(categoryId, null, null, List.of()));
  }

  @Override
  public Optional<Response> find(UUID userId, int categoryId, LocalDate date) {
    return store.find(categoryId, date, preferences.get(userId).ideaType());
  }

  @Override
  public PopularKeywords popularKeywords() {
    return store.latestPopularKeywords().orElseGet(() -> popularKeywords(null, Map.of()));
  }

  private PopularKeywords popularKeywords(
      LocalDate date, Map<Integer, List<KeywordDetail>> keywordsByCategory) {
    return new PopularKeywords(
        date,
        SUPPORTED_CATEGORY_IDS.stream()
            .map(id -> {
              List<KeywordDetail> details = keywordsByCategory.getOrDefault(id, List.of());
              return new CategoryKeywords(
                  id, details.stream().map(KeywordDetail::keyword).toList(), details);
            })
            .toList());
  }

  @Override
  public void collect(LocalDate date) {
    if (!store.claim(date)) {
      return;
    }
    Map<Integer, Category> categories = new LinkedHashMap<>();
    Map<Integer, Map<String, Trend>> groups = new HashMap<>();
    List<Trend> trends;
    try {
      trends = trending.koreanTrends();
    } catch (RuntimeException exception) {
      log.error("Trend keyword collection failed for date {} ({})", date, exception.getMessage());
      trends = List.of();
    }
    for (Trend trend :
        trends.stream()
            .filter(candidate -> SUPPORTED_KEYWORD_SCRIPTS.matcher(candidate.keyword()).matches())
            .sorted(PRIORITY)
            .toList()) {
      for (Category inputCategory : trend.categories()) {
        var mapped = TrendCategory.fromSerpApi(inputCategory.id());
        if (mapped.isEmpty()) {
          continue;
        }
        Category category =
            mapped.get() == TrendCategory.SHOPPING_FASHION
                ? mapped.get().category()
                : inputCategory;
        categories.putIfAbsent(category.id(), category);
        Map<String, Trend> group =
            groups.computeIfAbsent(category.id(), id -> new LinkedHashMap<>());
        if (group.size() < 5) {
          group.putIfAbsent(trend.keyword(), trend);
        }
      }
    }

    Map<Integer, List<KeywordDetail>> selectedKeywords = new HashMap<>();

    Map<Integer, Map<String, TrendEvidence>> selectedByCategory = new HashMap<>();
    Map<Integer, List<String>> historyByCategory = new HashMap<>();
    for (int categoryId : SUPPORTED_CATEGORY_IDS) {
      TrendCategory trendCategory = TrendCategory.find(categoryId).orElseThrow();
      Category category = categories.getOrDefault(categoryId, trendCategory.category());
      List<String> history = store.recentKeywords(categoryId, date);
      var candidates = groups.getOrDefault(categoryId, Map.of());
      var selected = selectEvidence(date, category, trendCategory.supplementQueries(), candidates);
      categories.putIfAbsent(categoryId, category);
      selectedByCategory.put(categoryId, selected);
      historyByCategory.put(categoryId, history);
      selectedKeywords.put(categoryId, popularKeywordDetails(selected, history));
    }
    store.savePopularKeywords(popularKeywords(date, selectedKeywords));

    Map<String, List<Source>> sources = new HashMap<>();
    for (int categoryId : SUPPORTED_CATEGORY_IDS) {
      TrendCategory trendCategory = TrendCategory.find(categoryId).orElseThrow();
      Category category = categories.get(categoryId);
      var selected = selectedByCategory.get(categoryId);
      List<String> history = historyByCategory.get(categoryId);
      Map<String, TrendEvidence> evidence = new LinkedHashMap<>();
      if (selected.size() >= TrendIdeaAnalyzer.TOP_CARD_COUNT) {
        selected.keySet().stream()
            .limit(TrendIdeaAnalyzer.TOP_CARD_COUNT)
            .forEach(keyword -> evidence.put(keyword, selected.get(keyword)));
      }
      if (!evidence.isEmpty()) {
        enrichSelectedEvidence(evidence, date, categoryId, trendCategory.searchLabel(), sources);
      }
      for (IdeaType ideaType : IdeaType.values()) {
        try {
          List<Card> cards =
              evidence.isEmpty() ? List.of() : analyzeWithRetry(category, ideaType, date, evidence);
          if (cards.isEmpty()) {
            List<Card> previous =
                store
                    .previousCards(categoryId, ideaType.name(), date)
                    .map(Response::cards)
                    .orElse(List.of());
            cards = HistoricalTrendCards.complete(categoryId, ideaType, previous, history);
          }
          if (!cards.isEmpty()) {
            store.save(new Response(categoryId, category.name(), date, cards, ideaType.name()));
          }
        } catch (RuntimeException exception) {
          log.error(
              "Trend idea fallback or save failed for date {} category {} type {} ({}: {})",
              date,
              categoryId,
              ideaType,
              exception.getClass().getSimpleName(),
              exception.getMessage());
        }
      }
    }
  }

  private List<KeywordDetail> popularKeywordDetails(
      Map<String, TrendEvidence> selected, List<String> history) {
    Map<String, KeywordDetail> details = new LinkedHashMap<>();
    for (var candidate : selected.values()) {
      String keyword = candidate.trend().keyword();
      details.put(
          keyword.toLowerCase(Locale.ROOT),
          new KeywordDetail(keyword, candidate.keywordSource().name()));
    }
    for (String keyword : history) {
      if (details.size() == KEYWORD_SELECTION_COUNT) {
        break;
      }
      if (SUPPORTED_KEYWORD_SCRIPTS.matcher(keyword).matches()) {
        details.putIfAbsent(
            keyword.toLowerCase(Locale.ROOT),
            new KeywordDetail(keyword, TrendEvidence.KeywordSource.HISTORICAL.name()));
      }
    }
    return List.copyOf(details.values());
  }

  private Map<String, TrendEvidence> selectEvidence(
      LocalDate date, Category category, List<String> queries, Map<String, Trend> candidates) {
    Map<String, TrendEvidence> evidence = new LinkedHashMap<>();
    Set<String> keywords = new HashSet<>();
    Set<String> seenTitles = new HashSet<>();
    for (int start : List.of(1, 21, 41)) {
      if (evidence.size() == KEYWORD_SELECTION_COUNT) {
        break;
      }
      selectEvidencePage(
          date, category, queries, candidates, start, evidence, keywords, seenTitles);
    }
    if (evidence.size() < KEYWORD_SELECTION_COUNT) {
      log.error(
          "Keyword selection returned {} of {} required keywords for date {} category {}",
          evidence.size(),
          KEYWORD_SELECTION_COUNT,
          date,
          category.id());
    }
    return evidence;
  }

  private void selectEvidencePage(
      LocalDate date,
      Category category,
      List<String> queries,
      Map<String, Trend> candidates,
      int start,
      Map<String, TrendEvidence> evidence,
      Set<String> keywords,
      Set<String> seenTitles) {
    List<List<Source>> results = new ArrayList<>();
    for (String query : queries) {
      try {
        results.add(
            start == 1 ? naver.supplementSources(query) : naver.supplementSources(query, start));
      } catch (RuntimeException exception) {
        log.error(
            "Supplement keyword search failed for date {} category {} query {} ({})",
            date,
            category.id(),
            query,
            exception.getMessage());
      }
    }
    Map<String, Source> unique = new LinkedHashMap<>();
    Map<String, Integer> countsByType = new HashMap<>();
    int maxResults = results.stream().mapToInt(List::size).max().orElse(0);
    for (int index = 0; index < maxResults && unique.size() < 60; index++) {
      for (List<Source> result : results) {
        if (index >= result.size()) {
          continue;
        }
        Source source = result.get(index);
        int count = countsByType.getOrDefault(source.type(), 0);
        String title = source.title().strip();
        if (count < 20 && seenTitles.add(title)) {
          unique.put(title, source);
          countsByType.put(source.type(), count + 1);
        }
      }
    }
    List<Source> pool = List.copyOf(unique.values());
    if (start != 1 && pool.isEmpty()) {
      return;
    }
    List<String> remainingCandidates =
        candidates.keySet().stream()
            .filter(keyword -> !keywords.contains(keyword.toLowerCase(Locale.ROOT)))
            .toList();
    try {
      var selected =
          analyzer.selectSupplementKeywords(
              category,
              List.copyOf(unique.keySet()),
              remainingCandidates,
              KEYWORD_SELECTION_COUNT - evidence.size());
      for (var selection : selected) {
        String keyword = selection.keyword().strip();
        if (!SUPPORTED_KEYWORD_SCRIPTS.matcher(keyword).matches()
            || keywords.contains(keyword.toLowerCase(Locale.ROOT))) {
          continue;
        }
        List<Source> cited =
            selection.titleIds().stream()
                .filter(id -> id >= 1 && id <= pool.size())
                .distinct()
                .map(id -> pool.get(id - 1))
                .toList();
        Trend trend = candidates.get(keyword);
        if (trend == null && cited.isEmpty()) {
          continue;
        }
        keywords.add(keyword.toLowerCase(Locale.ROOT));
        evidence.put(
            keyword,
            new TrendEvidence(
                trend != null ? trend : new Trend(keyword, 0, 0, null, List.of(category)),
                List.of(),
                cited,
                trend == null));
        if (evidence.size() == KEYWORD_SELECTION_COUNT) {
          break;
        }
      }
    } catch (RuntimeException exception) {
      log.error(
          "Supplement keyword selection failed for date {} category {} ({})",
          date,
          category.id(),
          exception.getMessage());
    }
  }

  private void enrichSelectedEvidence(
      Map<String, TrendEvidence> evidence,
      LocalDate date,
      int categoryId,
      String searchLabel,
      Map<String, List<Source>> sources) {
    Map<String, List<TrendEvidence.Interest>> interest = Map.of();
    try {
      interest = naver.interest(List.copyOf(evidence.keySet()), date.minusDays(1));
    } catch (RuntimeException exception) {
      log.error(
          "Trend interest collection failed for date {} category {} ({})",
          date,
          categoryId,
          exception.getMessage());
    }
    for (var entry : evidence.entrySet()) {
      String keyword = entry.getKey();
      TrendEvidence candidate = entry.getValue();
      Map<String, Source> collected = new LinkedHashMap<>();
      candidate.sources().forEach(source -> collected.putIfAbsent(source.url(), source));
      try {
        sources
            .computeIfAbsent(keyword + " " + searchLabel, naver::sources)
            .forEach(source -> collected.putIfAbsent(source.url(), source));
      } catch (RuntimeException exception) {
        log.error(
            "Trend evidence collection failed for date {} category {} keyword {} ({})",
            date,
            categoryId,
            keyword,
            exception.getMessage());
      }
      entry.setValue(
          new TrendEvidence(
              candidate.trend(),
              interest.getOrDefault(keyword, List.of()),
              List.copyOf(collected.values()),
              candidate.naverSupplement()));
    }
  }

  private List<Card> analyzeWithRetry(
      Category category, IdeaType ideaType, LocalDate date, Map<String, TrendEvidence> evidence) {
    List<RecentIdea> recentIdeas = store.recentIdeas(category.id(), ideaType.name(), date);
    int maxAttempts = 2;
    for (int attempt = 1; attempt <= maxAttempts; attempt++) {
      try {
        return analyze(category, ideaType, evidence, recentIdeas);
      } catch (RuntimeException exception) {
        log.error(
            "Trend idea analysis failed for date {} category {} type {} attempt {}/{} ({}: {})",
            date,
            category.id(),
            ideaType,
            attempt,
            maxAttempts,
            exception.getClass().getSimpleName(),
            exception.getMessage());
        if (Thread.currentThread().isInterrupted()) {
          break;
        }
      }
    }
    return List.of();
  }

  private List<Card> analyze(
      Category category,
      IdeaType ideaType,
      Map<String, TrendEvidence> evidence,
      List<RecentIdea> recentIdeas) {
    List<Analysis> rankings =
        analyzer.analyze(category, ideaType, List.copyOf(evidence.values()), recentIdeas);
    int expectedCount = TrendIdeaAnalyzer.TOP_CARD_COUNT;
    if (rankings == null || rankings.size() != expectedCount) {
      throw new IllegalStateException(
          "GPT rankings count mismatch (expected "
              + expectedCount
              + ", received "
              + (rankings == null ? 0 : rankings.size())
              + ")");
    }
    Set<Integer> ranks = new HashSet<>();
    Set<String> rankedKeywords = new HashSet<>();
    List<Card> cards = new ArrayList<>();
    for (Analysis analysis : rankings) {
      TrendEvidence candidate = evidence.get(analysis.keyword());
      int rank = analysis.rank();
      if (candidate == null) {
        throw invalidAnalysis(rank, "keyword is missing or does not match an input candidate");
      }
      if (rank < 1 || rank > expectedCount) {
        throw invalidAnalysis(rank, "rank is outside 1.." + expectedCount);
      }
      if (!ranks.add(rank)) {
        throw invalidAnalysis(rank, "rank is duplicated");
      }
      validateAnalysisText(analysis);
      if (!rankedKeywords.add(analysis.keyword())) {
        throw invalidAnalysis(rank, "keyword is duplicated");
      }
      List<Integer> sourceIds = verifiedSourceIds(analysis, candidate);
      if (rank <= TrendIdeaAnalyzer.TOP_CARD_COUNT) {
        Trend trend = candidate.trend();
        CardNews news = cardNews(analysis, candidate, sourceIds);
        List<TrendIdeas.Citation> citations =
            sourceIds.stream()
                .map(id -> candidate.sources().get(id - 1))
                .map(source ->
                    new TrendIdeas.Citation(
                        source.type(), source.title(), source.excerpt(), source.url()))
                .toList();
        cards.add(
            new Card(
                rank,
                trend.keyword(),
                trend.startedAt() == null ? null : trend.searchVolume(),
                trend.startedAt() == null ? null : trend.increasePercentage(),
                trend.startedAt(),
                candidate.naverInterest().stream()
                    .map(point -> new TrendIdeas.Interest(point.date(), point.ratio()))
                    .toList(),
                analysis.background(),
                analysis.reactions(),
                analysis.painPoints(),
                analysis.idea(),
                analysis.targetCustomer(),
                analysis.coreFeatures(),
                citations,
                news,
                candidate.keywordSource().name()));
      }
    }
    return cards.stream().sorted(Comparator.comparingInt(Card::rank)).toList();
  }

  private CardNews cardNews(Analysis analysis, TrendEvidence candidate, List<Integer> sourceIds) {
    CardNews news = analysis.cardNews();
    if (news == null || news.idea() == null) {
      return news;
    }
    var idea = news.idea();
    int rank = analysis.rank();
    if (!analysis.keyword().equals(idea.keyword())) {
      throw invalidAnalysis(rank, "cardNews.idea.keyword differs from the candidate keyword");
    }
    List<Integer> picks = idea.picks();
    if (picks == null) {
      throw invalidAnalysis(rank, "cardNews.idea.picks is missing");
    }
    if (picks.size() != 3) {
      throw invalidAnalysis(
          rank,
          "cardNews.idea.picks must have exactly 3 IDs (received "
              + picks.size()
              + ", collected sources "
              + candidate.sources().size()
              + ")");
    }
    if (new HashSet<>(picks).size() != picks.size()) {
      throw invalidAnalysis(rank, "cardNews.idea.picks contains duplicate IDs");
    }
    if (picks.stream().anyMatch(id -> !isValidSourceId(id, candidate))) {
      throw invalidAnalysis(
          rank,
          "cardNews.idea.picks contains IDs outside the collected sources ("
              + candidate.sources().size()
              + " available sources)");
    }
    for (int id : picks) {
      if (!sourceIds.contains(id)) {
        sourceIds.add(id);
      }
    }
    // API picks are 1-based positions in the saved card's sources array.
    return new CardNews(
        news.title(),
        news.slides(),
        idea.withPicks(picks.stream().map(id -> sourceIds.indexOf(id) + 1).toList()));
  }

  private List<Integer> verifiedSourceIds(Analysis analysis, TrendEvidence candidate) {
    List<Integer> ids = analysis.sourceIds();
    if (ids == null || ids.stream().anyMatch(id -> !isValidSourceId(id, candidate))) {
      throw invalidAnalysis(
          analysis.rank(),
          "sourceIds is missing or contains an invalid ID ("
              + candidate.sources().size()
              + " available sources)");
    }
    return new ArrayList<>(new LinkedHashSet<>(ids));
  }

  private boolean isValidSourceId(Integer id, TrendEvidence candidate) {
    return id != null && id >= 1 && id <= candidate.sources().size();
  }

  private void validateAnalysisText(Analysis analysis) {
    int rank = analysis.rank();
    requireText(rank, "background", analysis.background());
    requireText(rank, "reactions", analysis.reactions());
    requireText(rank, "painPoints", analysis.painPoints());
    requireText(rank, "idea", analysis.idea());
    requireText(rank, "targetCustomer", analysis.targetCustomer());
    List<String> features = analysis.coreFeatures();
    if (features == null || features.isEmpty()) {
      throw invalidAnalysis(rank, "coreFeatures is missing or empty");
    }
    for (int index = 0; index < features.size(); index++) {
      requireText(rank, "coreFeatures[" + index + "]", features.get(index));
    }
  }

  private void requireText(int rank, String field, String value) {
    if (value == null || value.isBlank()) {
      throw invalidAnalysis(rank, field + " is missing or blank");
    }
  }

  private IllegalStateException invalidAnalysis(int rank, String reason) {
    return new IllegalStateException(
        "GPT analysis validation failed at rank " + rank + " (" + reason + ")");
  }
}
