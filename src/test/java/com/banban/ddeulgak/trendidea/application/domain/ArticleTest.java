package com.banban.ddeulgak.trendidea.application.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.banban.ddeulgak.trendidea.application.domain.Article.Exclusion;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ArticleTest {
  private static final String BODY = "가".repeat(150);

  @ParameterizedTest
  @CsvSource(
      nullValues = "NONE",
      value = {
        "김기자, '', NONE",
        "OSEN, '', AFFILIATE",
        "조선일보 김기자, '', AFFILIATE",
        "뉴스1, '', WIRE",
        "김기자, (서울=연합뉴스) 김기자 기자, WIRE",
        "김기자, 연합뉴스 보도에 따르면 요금이 올랐다, NONE",
        "김기자, 무단 전재 및 AI 학습 금지, AI_USE_PROHIBITED",
        "김기자, AI 학습 열풍이 불었다, NONE"
      })
  void marksArticlesThatCannotBeUsed(String author, String text, Exclusion expected) {
    assertThat(article(author, BODY + text).exclusion()).isEqualTo(expected);
  }

  @Test
  void marksShortArticles() {
    assertThat(article("김기자", "가".repeat(149)).exclusion()).isEqualTo(Exclusion.TOO_SHORT);
  }

  @Test
  void keepsOnlyTheFirst300CharactersOfTheLead() {
    assertThat(article("김기자", "가".repeat(400)).lead()).hasSize(300);
  }

  private Article article(String author, String body) {
    return Article.of("https://example.com/1", "언론사", "제목", body, Instant.EPOCH, author, body);
  }
}
