package com.banban.ddeulgak.trendidea.application.port.in;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TrendIdeas {
  Response latest(UUID userId, int categoryId);

  PopularKeywords popularKeywords();

  record PopularKeywords(LocalDate date, List<CategoryKeywords> categories) {}

  record CategoryKeywords(
      int categoryId, List<String> keywords, List<KeywordDetail> keywordDetails) {
    public CategoryKeywords {
      if (keywordDetails == null) {
        keywordDetails =
            keywords.stream().map(keyword -> new KeywordDetail(keyword, null)).toList();
      }
    }
  }

  record KeywordDetail(String keyword, String keywordSource) {}

  Optional<Response> find(UUID userId, int categoryId, LocalDate date);

  record Response(
      int categoryId, String categoryName, LocalDate date, List<Card> cards, String ideaType) {
    public Response(int categoryId, String categoryName, LocalDate date, List<Card> cards) {
      this(categoryId, categoryName, date, cards, "LEGACY");
    }
  }

  enum IdeaType {
    MEME_TREND,
    PRACTICAL_TOOL,
    MONETIZATION
  }

  record Card(
      int rank,
      String keyword,
      Long searchVolume,
      Long increasePercentage,
      Instant startedAt,
      List<Interest> naverInterest,
      String background,
      String reactions,
      String painPoints,
      String idea,
      String targetCustomer,
      List<String> coreFeatures,
      List<Citation> sources,
      GenerateCardNews.CardNews cardNews,
      String keywordSource) {
    public long naverIncreasePercentage() {
      if (naverInterest == null) {
        return 50;
      }
      var positiveRatios =
          naverInterest.stream()
              .filter(point -> point.date() != null)
              .mapToDouble(Interest::ratio)
              .filter(ratio -> Double.isFinite(ratio) && ratio > 0)
              .summaryStatistics();
      if (positiveRatios.getCount() < 2) {
        return 50;
      }
      return Math.round(positiveRatios.getMax() / positiveRatios.getMin() * 100);
    }
  }

  record Interest(LocalDate date, double ratio) {}

  record Citation(String type, String title, String excerpt, String url, String press) {
    public Citation(String type, String title, String excerpt, String url) {
      this(type, title, excerpt, url, null);
    }
  }
}
