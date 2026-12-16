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
import com.banban.ddeulgak.trendidea.application.port.out.TrendIdeaStore;
import com.banban.ddeulgak.trendidea.application.port.out.TrendingSearches;
import com.banban.ddeulgak.user.application.port.in.GetUserPreferenceUseCase;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
class TrendIdeaService implements CollectTrendIdeas, TrendIdeas {
  private static final Logger log = LoggerFactory.getLogger(TrendIdeaService.class);
  private static final List<Integer> SUPPORTED_CATEGORY_IDS = TrendCategory.ids();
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

  private PopularKeywords popularKeywords(LocalDate date, Map<Integer, Map<String, Trend>> groups) {
    return new PopularKeywords(
        date,
        SUPPORTED_CATEGORY_IDS.stream()
            .map(id ->
                new CategoryKeywords(id, List.copyOf(groups.getOrDefault(id, Map.of()).keySet())))
            .toList());
  }

  @Override
  public void collect(LocalDate date) {
    if (!store.claim(date)) {
      return;
    }
    Map<Integer, Category> categories = new LinkedHashMap<>();
    Map<Integer, Map<String, Trend>> groups = new HashMap<>();
    for (Trend trend : trending.koreanTrends().stream().sorted(PRIORITY).toList()) {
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

    store.savePopularKeywords(popularKeywords(date, groups));

    for (int categoryId : SUPPORTED_CATEGORY_IDS) {
      if (!groups.containsKey(categoryId)) {
        List<String> previous = store.recentKeywords(categoryId, date);
        if (!previous.isEmpty()) {
          Category category = TrendCategory.find(categoryId).orElseThrow().category();
          Map<String, Trend> fallback = new LinkedHashMap<>();
          for (String keyword : previous) {
            fallback.putIfAbsent(keyword, new Trend(keyword, 0, 0, null, List.of(category)));
          }
          groups.put(categoryId, fallback);
          categories.put(categoryId, category);
        }
      }
    }

    Map<String, List<Source>> sources = new HashMap<>();
    for (Category category : categories.values()) {
      try {
        var evidence =
            collectEvidence(List.copyOf(groups.get(category.id()).values()), date, sources);
        for (IdeaType ideaType : IdeaType.values()) {
          try {
            store.save(
                new Response(
                    category.id(),
                    category.name(),
                    date,
                    analyze(category, ideaType, evidence),
                    ideaType.name()));
          } catch (RuntimeException exception) {
            log.error(
                "Trend idea analysis failed for date {} category {} type {} ({})",
                date,
                category.id(),
                ideaType,
                exception.getMessage());
          }
        }
      } catch (RuntimeException exception) {
        log.error(
            "Trend evidence collection failed for date {} category {} ({})",
            date,
            category.id(),
            exception.getMessage());
      }
    }
  }

  private Map<String, TrendEvidence> collectEvidence(
      List<Trend> candidates, LocalDate date, Map<String, List<Source>> sources) {
    var interest =
        naver.interest(candidates.stream().map(Trend::keyword).toList(), date.minusDays(1));
    Map<String, TrendEvidence> evidence = new LinkedHashMap<>();
    for (Trend candidate : candidates) {
      String keyword = candidate.keyword();
      evidence.put(
          keyword,
          new TrendEvidence(
              candidate,
              interest.getOrDefault(keyword, List.of()),
              sources.computeIfAbsent(keyword, naver::sources)));
    }

    return evidence;
  }

  private List<Card> analyze(
      Category category, IdeaType ideaType, Map<String, TrendEvidence> evidence) {
    List<Analysis> rankings = analyzer.analyze(category, ideaType, List.copyOf(evidence.values()));
    int expectedCount = Math.max(evidence.size(), TrendIdeaAnalyzer.TOP_CARD_COUNT);
    if (rankings == null || rankings.size() != expectedCount) {
      throw new IllegalStateException(
          "GPT rankings count mismatch (expected "
              + expectedCount
              + ", received "
              + (rankings == null ? 0 : rankings.size())
              + ")");
    }
    Set<Integer> ranks = new HashSet<>();
    Map<String, Set<String>> ideasByKeyword = new HashMap<>();
    List<Card> cards = new ArrayList<>();
    for (Analysis analysis : rankings) {
      TrendEvidence candidate = evidence.get(analysis.keyword());
      int rank = analysis.rank();
      if (candidate == null
          || rank < 1
          || rank > expectedCount
          || !ranks.add(rank)
          || !hasAnalysisText(analysis)) {
        throw new IllegalStateException("GPT returned an invalid candidate analysis or rank");
      }
      if (!ideasByKeyword
          .computeIfAbsent(analysis.keyword(), keyword -> new HashSet<>())
          .add(analysis.idea().strip())) {
        throw new IllegalStateException("GPT returned a duplicate idea for the same keyword");
      }
      List<TrendIdeas.Citation> verifiedSources = verifiedSources(analysis, candidate);
      if (rank <= TrendIdeaAnalyzer.TOP_CARD_COUNT) {
        Trend trend = candidate.trend();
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
                verifiedSources,
                cardNews(analysis)));
      }
    }
    if (ideasByKeyword.size() != evidence.size()) {
      throw new IllegalStateException("GPT did not cover every keyword");
    }
    return cards.stream().sorted(Comparator.comparingInt(Card::rank)).toList();
  }

  private CardNews cardNews(Analysis analysis) {
    CardNews news = analysis.cardNews();
    if (news == null || news.idea() == null) {
      return news;
    }
    var idea = news.idea();
    List<Integer> sourceIds = analysis.sourceIds().stream().distinct().toList();
    if (!analysis.keyword().equals(idea.keyword())
        || idea.picks() == null
        || idea.picks().size() > 3
        || new HashSet<>(idea.picks()).size() != idea.picks().size()
        || !sourceIds.containsAll(idea.picks())) {
      throw new IllegalStateException("GPT returned invalid card news citations");
    }
    // API picks are 1-based positions in the saved card's sources array.
    return new CardNews(
        news.title(),
        news.slides(),
        idea.withPicks(idea.picks().stream().map(id -> sourceIds.indexOf(id) + 1).toList()));
  }

  private List<TrendIdeas.Citation> verifiedSources(Analysis analysis, TrendEvidence candidate) {
    List<Integer> ids = analysis.sourceIds();
    if (ids == null
        || ids.stream().anyMatch(id -> id == null || id < 1 || id > candidate.sources().size())) {
      throw new IllegalStateException("GPT returned unverified or missing source IDs");
    }
    return ids.stream()
        .distinct()
        .map(id -> candidate.sources().get(id - 1))
        .map(source ->
            new TrendIdeas.Citation(source.type(), source.title(), source.excerpt(), source.url()))
        .toList();
  }

  private boolean hasAnalysisText(Analysis analysis) {
    return hasText(analysis.background())
        && hasText(analysis.reactions())
        && hasText(analysis.painPoints())
        && hasText(analysis.idea())
        && hasText(analysis.targetCustomer())
        && analysis.coreFeatures() != null
        && !analysis.coreFeatures().isEmpty()
        && analysis.coreFeatures().stream().allMatch(this::hasText);
  }

  private boolean hasText(String value) {
    return value != null && !value.isBlank();
  }
}
