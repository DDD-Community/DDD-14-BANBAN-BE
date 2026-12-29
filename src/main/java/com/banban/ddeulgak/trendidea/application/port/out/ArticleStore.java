package com.banban.ddeulgak.trendidea.application.port.out;

import com.banban.ddeulgak.trendidea.application.domain.Article;

public interface ArticleStore {
  boolean exists(String url);

  void save(Article article);
}
