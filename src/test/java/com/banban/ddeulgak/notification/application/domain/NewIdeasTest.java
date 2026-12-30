package com.banban.ddeulgak.notification.application.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class NewIdeasTest {

  static final LocalDate DATE = LocalDate.of(2026, 12, 29);

  @Test
  void namesFirstIdeaAndCountsTheRest() {
    assertThat(NewIdeas.of(DATE, List.of("동네 러닝 코치 1회권", "두쫀쿠 재고 지도", "MCP 서버 비교 보드")))
        .hasValueSatisfying(ideas -> {
          assertThat(ideas.summary()).isEqualTo("동네 러닝 코치 1회권 외 2개");
          assertThat(ideas.pushBody()).isEqualTo("동네 러닝 코치 1회권 외 2개의 아이디어가 도착했어요");
        });
  }

  @Test
  void singleIdeaIsNotFollowedByACount() {
    assertThat(NewIdeas.of(DATE, List.of("두쫀쿠 재고 지도")))
        .hasValueSatisfying(ideas -> {
          assertThat(ideas.summary()).isEqualTo("두쫀쿠 재고 지도");
          assertThat(ideas.pushBody()).isEqualTo("두쫀쿠 재고 지도 아이디어가 도착했어요");
        });
  }

  @Test
  void noIdeasMeansNoMessage() {
    assertThat(NewIdeas.of(DATE, List.of())).isEmpty();
  }
}
