package com.banban.ddeulgak.trendidea.application.port.out;

import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas.PopularKeywords;
import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas.Response;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface TrendIdeaStore {
  void save(List<Response> responses);

  List<Response> between(LocalDate from, LocalDate to);

  Optional<PopularKeywords> latestPopularKeywords();

  Optional<Response> latest(int categoryId, String ideaType);

  Optional<Response> find(int categoryId, LocalDate date, String ideaType);
}
