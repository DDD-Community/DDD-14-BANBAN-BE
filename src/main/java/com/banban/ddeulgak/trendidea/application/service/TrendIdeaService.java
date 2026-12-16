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
import java.util.LinkedHashSet;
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
      log.info("Trend idea batch skipped for date {}: already claimed", date);
      return;
    }
    log.info("Trend idea batch started for date {}", date);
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

    var keywords = popularKeywords(date, groups);
    store.savePopularKeywords(keywords);
    log.info(
        "Trend keyword snapshot saved for date {}: counts by category {}",
        date,
        keywords.categories().stream()
            .collect(
                java.util.stream.Collectors.toMap(
                    CategoryKeywords::categoryId, category -> category.keywords().size())));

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
          log.info(
              "Trend idea category {} for date {} uses {} historical keywords",
              categoryId,
              date,
              fallback.size());
        } else {
          log.info(
              "Trend idea category {} skipped for date {}: no current or historical keywords",
              categoryId,
              date);
        }
      }
    }

    int saved = 0;
    int failed = 0;
    Map<String, List<Source>> sources = new HashMap<>();
    for (Category category : categories.values()) {
      try {
        log.info(
            "Trend evidence collection started for date {} category {} ({} candidates)",
            date,
            category.id(),
            groups.get(category.id()).size());
        var evidence =
            collectEvidence(List.copyOf(groups.get(category.id()).values()), date, sources);
        for (IdeaType ideaType : IdeaType.values()) {
          log.info(
              "Trend idea analysis started for date {} category {} type {}",
              date,
              category.id(),
              ideaType);
          String stage = "analysis";
          try {
            List<Card> cards = analyze(category, ideaType, evidence);
            stage = "save";
            store.save(new Response(category.id(), category.name(), date, cards, ideaType.name()));
            saved++;
            log.info(
                "Trend idea cards saved for date {} category {} type {} ({} cards)",
                date,
                category.id(),
                ideaType,
                cards.size());
          } catch (RuntimeException exception) {
            failed++;
            log.error(
                "Trend idea {} failed for date {} category {} type {} ({}: {})",
                stage,
                date,
                category.id(),
                ideaType,
                exception.getClass().getSimpleName(),
                exception.getMessage());
          }
        }
      } catch (RuntimeException exception) {
        failed += IdeaType.values().length;
        log.error(
            "Trend evidence collection failed for date {} category {} ({})",
            date,
            category.id(),
            exception.getMessage());
      }
    }
    int skipped = (SUPPORTED_CATEGORY_IDS.size() - categories.size()) * IdeaType.values().length;
    log.info(
        "Trend idea batch finished for date {} ({} saved, {} failed, {} skipped combinations)",
        date,
        saved,
        failed,
        skipped);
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
      if (!ideasByKeyword
          .computeIfAbsent(analysis.keyword(), keyword -> new HashSet<>())
          .add(analysis.idea().strip())) {
        throw new IllegalStateException("GPT returned a duplicate idea for the same keyword");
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
                news));
      }
    }
    if (ideasByKeyword.size() != evidence.size()) {
      throw new IllegalStateException("GPT did not cover every keyword");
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
    if (picks.size() > 3) {
      throw invalidAnalysis(rank, "cardNews.idea.picks contains more than 3 IDs");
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
