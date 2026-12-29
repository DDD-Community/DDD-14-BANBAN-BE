package com.banban.ddeulgak.trendidea.application.domain;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

public record IdeaCandidate(IdeaDraft draft, List<Article> articles) {
  public Instant latestPublishedAt() {
    return articles.stream().map(Article::publishedAt).max(Comparator.naturalOrder()).orElseThrow();
  }
}
