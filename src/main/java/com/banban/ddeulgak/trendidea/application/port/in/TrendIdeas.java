package com.banban.ddeulgak.trendidea.application.port.in;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public interface TrendIdeas {
  Response latest(int categoryId);

  record Response(int categoryId, String categoryName, LocalDate date, List<Card> cards) {}

  record Card(
      int rank,
      String keyword,
      long searchVolume,
      long increasePercentage,
      Instant startedAt,
      List<Interest> naverInterest,
      String background,
      String reactions,
      String painPoints,
      String idea,
      String targetCustomer,
      List<String> coreFeatures,
      List<Citation> sources) {}

  record Interest(LocalDate date, double ratio) {}

  record Citation(String type, String title, String excerpt, String url) {}
}
