package com.banban.ddeulgak.trendidea.adapter.out;

import static org.assertj.core.api.Assertions.assertThat;

import com.banban.ddeulgak.IntegrationTest;
import com.banban.ddeulgak.trendidea.application.domain.Article;
import com.banban.ddeulgak.trendidea.application.domain.Article.Exclusion;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

@IntegrationTest
@Transactional
class IdeaPipelineStoreIntegrationTest {
  @Autowired PostgresArticleStore articles;

  @Test
  void readsUsableArticlesInThePeriodLatestFirst() {
    Instant from = Instant.parse("2020-01-01T00:00:00Z");
    Instant to = Instant.parse("2020-01-08T00:00:00Z");
    var first = article("first", from, null);
    var second = article("second", from.plusSeconds(1), null);
    articles.save(first);
    articles.save(second);
    articles.save(article("excluded", from, Exclusion.WIRE));
    articles.save(article("before", from.minusSeconds(1), null));
    articles.save(article("after", to, null));

    assertThat(articles.published(from, to)).containsExactly(second, first);
  }

  private Article article(String name, Instant publishedAt, Exclusion exclusion) {
    return new Article("https://example.com/" + name, "언론사", "제목", "앞부분", publishedAt, exclusion);
  }
}
