package com.banban.ddeulgak.trendidea.adapter.out;

import com.banban.ddeulgak.trendidea.application.domain.Article;
import com.banban.ddeulgak.trendidea.application.port.out.ArticleStore;
import java.time.ZoneOffset;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
class PostgresArticleStore implements ArticleStore {
  private final JdbcTemplate jdbc;

  PostgresArticleStore(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public boolean exists(String url) {
    return Boolean.TRUE.equals(
        jdbc.queryForObject(
            "SELECT EXISTS (SELECT 1 FROM articles WHERE url = ?)", Boolean.class, url));
  }

  @Override
  public void save(Article article) {
    jdbc.update(
        """
        INSERT INTO articles (url, press, title, lead, published_at, exclusion)
        VALUES (?, ?, ?, ?, ?, ?)
        ON CONFLICT (url) DO NOTHING
        """,
        article.url(),
        article.press(),
        article.title(),
        article.lead(),
        article.publishedAt().atOffset(ZoneOffset.UTC),
        article.exclusion() == null ? null : article.exclusion().name());
  }
}
