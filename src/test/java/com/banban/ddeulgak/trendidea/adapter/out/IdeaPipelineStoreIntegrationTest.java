package com.banban.ddeulgak.trendidea.adapter.out;

import static org.assertj.core.api.Assertions.assertThat;

import com.banban.ddeulgak.IntegrationTest;
import com.banban.ddeulgak.trendidea.adapter.out.TrendGeminiClient.Completion;
import com.banban.ddeulgak.trendidea.application.domain.Article;
import com.banban.ddeulgak.trendidea.application.domain.Article.Exclusion;
import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

@IntegrationTest
@Transactional
class IdeaPipelineStoreIntegrationTest {
  @Autowired PostgresArticleStore articles;
  @Autowired AiCallLog calls;
  @Autowired JdbcTemplate jdbc;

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

  @Test
  void recordsCostOfEachCall() {
    calls.save("CARD", "{}", new Completion("답", "{}", "model", 1000, 200), null, 10);

    assertThat(jdbc.queryForObject("SELECT cost_usd FROM ai_calls", BigDecimal.class))
        .isEqualByComparingTo("0.0008");
  }

  private Article article(String name, Instant publishedAt, Exclusion exclusion) {
    return new Article("https://example.com/" + name, "언론사", "제목", "앞부분", publishedAt, exclusion);
  }
}
