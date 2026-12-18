package com.banban.ddeulgak.trendidea.application.port.in;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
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
    public Long naverIncreasePercentage(LocalDate snapshotDate) {
      if (snapshotDate == null || naverInterest == null) {
        return null;
      }
      var today = ratioOn(snapshotDate);
      var yesterday = ratioOn(snapshotDate.minusDays(1));
      if (today.isEmpty() || yesterday.isEmpty() || yesterday.getAsDouble() <= 0) {
        return null;
      }
      double baseline = yesterday.getAsDouble();
      return Math.round((today.getAsDouble() - baseline) / baseline * 100);
    }

    private OptionalDouble ratioOn(LocalDate date) {
      return naverInterest.stream()
          .filter(point -> date.equals(point.date()))
          .mapToDouble(Interest::ratio)
          .filter(ratio -> Double.isFinite(ratio) && ratio >= 0)
          .findFirst();
    }
  }

  record Interest(LocalDate date, double ratio) {}

  record Citation(String type, String title, String excerpt, String url) {}
}
