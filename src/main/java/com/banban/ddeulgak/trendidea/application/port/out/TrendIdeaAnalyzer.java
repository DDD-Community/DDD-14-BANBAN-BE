package com.banban.ddeulgak.trendidea.application.port.out;

import com.banban.ddeulgak.trendidea.application.domain.TrendEvidence;
import com.banban.ddeulgak.trendidea.application.domain.TrendEvidence.Category;
import com.banban.ddeulgak.trendidea.application.port.in.GenerateCardNews.CardNews;
import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas.IdeaType;
import java.util.List;

public interface TrendIdeaAnalyzer {
  int TOP_CARD_COUNT = 3;

  List<Analysis> analyze(
      Category category,
      IdeaType ideaType,
      List<TrendEvidence> candidates,
      List<RecentIdea> recentIdeas);

  List<Supplement> selectSupplementKeywords(
      Category category, List<String> titles, List<String> existing, int count);

  record RecentIdea(String keyword, String idea, String painPoints, List<String> coreFeatures) {}

  record Supplement(String keyword, List<Integer> titleIds) {}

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
