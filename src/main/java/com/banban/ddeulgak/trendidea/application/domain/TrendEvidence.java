package com.banban.ddeulgak.trendidea.application.domain;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record TrendEvidence(
    Trend trend, List<Interest> naverInterest, List<Source> sources, boolean naverSupplement) {
  public TrendEvidence(Trend trend, List<Interest> naverInterest, List<Source> sources) {
    this(trend, naverInterest, sources, false);
  }

  public KeywordSource keywordSource() {
    if (naverSupplement) {
      return KeywordSource.LLM_SUGGESTED;
    }
    return trend.startedAt() == null ? KeywordSource.HISTORICAL : KeywordSource.GOOGLE_TRENDS;
  }

  public enum KeywordSource {
    GOOGLE_TRENDS,
    LLM_SUGGESTED,
    HISTORICAL
  }

  public record Trend(
      String keyword,
      long searchVolume,
      long increasePercentage,
      Instant startedAt,
      List<Category> categories) {}

  public record Category(int id, String name) {}

  public record Interest(LocalDate date, double ratio) {}

  public record Source(String type, String title, String excerpt, String url) {}
}
