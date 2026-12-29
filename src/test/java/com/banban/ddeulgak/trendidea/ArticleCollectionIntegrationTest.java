package com.banban.ddeulgak.trendidea;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.banban.ddeulgak.IntegrationTest;
import com.banban.ddeulgak.trendidea.application.domain.Article;
import com.banban.ddeulgak.trendidea.application.domain.Article.Exclusion;
import com.banban.ddeulgak.trendidea.application.port.in.CollectArticles;
import com.banban.ddeulgak.trendidea.application.port.out.ArticleSource;
import com.banban.ddeulgak.trendidea.application.port.out.ArticleSource.Feed;
import com.banban.ddeulgak.trendidea.application.port.out.ArticleSource.Link;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@IntegrationTest
class ArticleCollectionIntegrationTest {
  @Autowired CollectArticles articles;
  @Autowired JdbcTemplate jdbc;
  @MockitoBean ArticleSource source;

  @Test
  void savesEachArticleOnceAndContinuesAfterFailures() {
    var brokenFeed = new Feed("컨슈머타임스", "https://example.com/broken");
    var feed = new Feed("텐아시아", "https://example.com/rss");
    var usable = new Link("텐아시아", "https://example.com/usable", "김기자");
    var wire = new Link("텐아시아", "https://example.com/wire", "뉴스1");
    var brokenPage = new Link("텐아시아", "https://example.com/broken-page", "김기자");
    when(source.feeds()).thenReturn(List.of(brokenFeed, feed));
    when(source.links(brokenFeed)).thenThrow(new IllegalStateException("unavailable"));
    when(source.links(feed)).thenReturn(List.of(brokenPage, usable, wire));
    when(source.read(brokenPage)).thenThrow(new IllegalStateException("unavailable"));
    when(source.read(usable)).thenReturn(article(usable, null));
    when(source.read(wire)).thenReturn(article(wire, Exclusion.WIRE));

    articles.collect();
    articles.collect();

    assertThat(
            jdbc.queryForList(
                "SELECT url || ' ' || coalesce(exclusion, 'USABLE') FROM articles ORDER BY url",
                String.class))
        .containsExactly("https://example.com/usable USABLE", "https://example.com/wire WIRE");
    verify(source, times(1)).read(usable);
    verify(source, times(1)).read(wire);
    verify(source, times(2)).read(brokenPage);
  }

  private Article article(Link link, Exclusion exclusion) {
    return new Article(
        link.url(), link.press(), "제목", "앞부분", Instant.parse("2026-12-29T05:33:00Z"), exclusion);
  }
}
