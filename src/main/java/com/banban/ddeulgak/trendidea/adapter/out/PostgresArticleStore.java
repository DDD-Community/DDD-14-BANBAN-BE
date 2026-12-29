package com.banban.ddeulgak.trendidea.adapter.out;

import com.banban.ddeulgak.trendidea.application.domain.Article;
import com.banban.ddeulgak.trendidea.application.port.out.ArticleStore;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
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

  @Override
  public List<Article> published(Instant from, Instant to) {
    return jdbc.query(
        """
        SELECT url, press, title, lead, published_at FROM articles
        WHERE exclusion IS NULL AND published_at >= ? AND published_at < ?
        ORDER BY published_at DESC, url
        """,
        (result, row) ->
            new Article(
                result.getString("url"),
                result.getString("press"),
                result.getString("title"),
                result.getString("lead"),
                result.getObject("published_at", OffsetDateTime.class).toInstant(),
                null),
        from.atOffset(ZoneOffset.UTC),
        to.atOffset(ZoneOffset.UTC));
  }
}
