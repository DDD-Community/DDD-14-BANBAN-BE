package com.banban.ddeulgak.trendidea.application.port.out;

import com.banban.ddeulgak.trendidea.application.domain.TrendEvidence;
import com.banban.ddeulgak.trendidea.application.domain.TrendEvidence.Category;
import com.banban.ddeulgak.trendidea.application.port.in.GenerateCardNews.CardNews;
import java.util.List;

public interface TrendIdeaAnalyzer {
  List<Analysis> analyze(Category category, List<TrendEvidence> candidates);

  record Analysis(
      int rank,
      String keyword,
      String background,
      String reactions,
      String painPoints,
      String idea,
      String targetCustomer,
      List<String> coreFeatures,
      List<Integer> sourceIds,
      CardNews cardNews) {}
}
