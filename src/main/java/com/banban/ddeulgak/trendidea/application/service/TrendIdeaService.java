package com.banban.ddeulgak.trendidea.application.service;

import com.banban.ddeulgak.trendidea.application.domain.TrendCategory;
import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas;
import com.banban.ddeulgak.trendidea.application.port.out.TrendIdeaStore;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
class TrendIdeaService implements TrendIdeas {
  private final TrendIdeaStore store;

  TrendIdeaService(TrendIdeaStore store) {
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
  public List<Response> find(LocalDate date) {
    return store.between(date, date.plusDays(1));
  }

  @Override
  public PopularKeywords popularKeywords() {
    return store
        .latestPopularKeywords()
        .orElseGet(() ->
            new PopularKeywords(
                null,
                TrendCategory.ids().stream()
                    .map(id -> new CategoryKeywords(id, List.of(), List.of()))
                    .toList()));
  }
}
