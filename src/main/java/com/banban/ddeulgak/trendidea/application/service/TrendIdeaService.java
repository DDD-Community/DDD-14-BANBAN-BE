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

  TrendIdeaService(
      TrendingSearches trending,
      NaverEvidence naver,
      TrendIdeaAnalyzer analyzer,
      TrendIdeaStore store) {
    this.trending = trending;
    this.naver = naver;
    this.analyzer = analyzer;
    this.store = store;
  }

  @Override
  public Response latest(int categoryId) {
    return store
        .latest(categoryId)
        .orElseGet(() -> new Response(categoryId, null, null, List.of()));
  }

  @Override
  public Optional<Response> find(int categoryId, LocalDate date) {
    return store.find(categoryId, date);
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
      for (Category category : trend.categories()) {
        if (!SUPPORTED_CATEGORY_IDS.contains(category.id())) {
          continue;
        }
        categories.putIfAbsent(category.id(), category);
        Map<String, Trend> group =
            groups.computeIfAbsent(category.id(), id -> new LinkedHashMap<>());
        if (group.size() < 5) {
          group.putIfAbsent(trend.keyword(), trend);
        }
      }
    }

    store.savePopularKeywords(popularKeywords(date, groups));

    Map<String, List<Source>> sources = new HashMap<>();
    for (Category category : categories.values()) {
      try {
        List<Trend> candidates = List.copyOf(groups.get(category.id()).values());
        store.save(
            new Response(
                category.id(),
                category.name(),
                date,
                analyze(category, candidates, date, sources)));
      } catch (RuntimeException exception) {
        log.error(
            "Trend idea collection failed for date {} category {} ({})",
            date,
            category.id(),
            exception.getMessage());
      }
    }
  }

  private List<Card> analyze(
      Category category,
      List<Trend> candidates,
      LocalDate date,
      Map<String, List<Source>> sources) {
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

    List<Analysis> rankings = analyzer.analyze(category, List.copyOf(evidence.values()));
    if (rankings == null || rankings.size() != candidates.size()) {
      throw new IllegalStateException(
          "GPT rankings count mismatch (expected "
              + candidates.size()
              + ", received "
              + (rankings == null ? 0 : rankings.size())
              + ")");
    }
    Set<Integer> ranks = new HashSet<>();
    Set<String> keywords = new HashSet<>();
    List<Card> cards = new ArrayList<>();
    for (Analysis analysis : rankings) {
      TrendEvidence candidate = evidence.get(analysis.keyword());
      int rank = analysis.rank();
      if (candidate == null
          || !keywords.add(analysis.keyword())
          || rank < 1
          || rank > candidates.size()
          || !ranks.add(rank)
          || !hasAnalysisText(analysis)) {
        throw new IllegalStateException("GPT returned an invalid candidate analysis or rank");
      }
      List<TrendIdeas.Citation> verifiedSources = verifiedSources(analysis, candidate);
      if (rank <= 3) {
        Trend trend = candidate.trend();
        cards.add(
            new Card(
                rank,
                trend.keyword(),
                trend.searchVolume(),
                trend.increasePercentage(),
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
        || (ids.isEmpty() && !candidate.sources().isEmpty())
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
