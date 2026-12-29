package com.banban.ddeulgak.trendidea.application.port.out;

import com.banban.ddeulgak.trendidea.application.domain.Article;
import java.time.Instant;
import java.util.List;

public interface ArticleStore {
  boolean exists(String url);

  void save(Article article);

  List<Article> published(Instant from, Instant to);
}
