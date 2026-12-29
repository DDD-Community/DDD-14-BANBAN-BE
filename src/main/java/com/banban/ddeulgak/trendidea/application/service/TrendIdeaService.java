package com.banban.ddeulgak.trendidea.application.service;

import com.banban.ddeulgak.trendidea.application.domain.TrendCategory;
import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas;
import com.banban.ddeulgak.trendidea.application.port.out.TrendIdeaStore;
import com.banban.ddeulgak.user.application.port.in.GetUserPreferenceUseCase;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
class TrendIdeaService implements TrendIdeas {
  private final TrendIdeaStore store;
  private final GetUserPreferenceUseCase preferences;

  TrendIdeaService(TrendIdeaStore store, GetUserPreferenceUseCase preferences) {
    this.store = store;
    this.preferences = preferences;
  }

  @Override
  public Response latest(UUID userId, int categoryId) {
    return store
        .latest(categoryId, preferences.get(userId).ideaType())
        .orElseGet(() -> new Response(categoryId, null, null, List.of()));
  }

  @Override
  public Optional<Response> find(UUID userId, int categoryId, LocalDate date) {
    return store.find(categoryId, date, preferences.get(userId).ideaType());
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
