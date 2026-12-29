package com.banban.ddeulgak.trendidea.application.port.out;

import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas.PopularKeywords;
import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas.Response;
import com.banban.ddeulgak.trendidea.application.port.out.TrendIdeaAnalyzer.RecentIdea;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface TrendIdeaStore {
  boolean claim(LocalDate date);

  void save(Response response);

  void saveAll(List<Response> responses);

  List<Response> between(LocalDate from, LocalDate to);

  void savePopularKeywords(PopularKeywords keywords);

  Optional<PopularKeywords> latestPopularKeywords();

  List<String> recentKeywords(int categoryId, LocalDate before);

  List<RecentIdea> recentIdeas(int categoryId, String ideaType, LocalDate before);

  Optional<Response> previousCards(int categoryId, String ideaType, LocalDate before);

  Optional<Response> latest(int categoryId, String ideaType);

  Optional<Response> find(int categoryId, LocalDate date, String ideaType);
}
