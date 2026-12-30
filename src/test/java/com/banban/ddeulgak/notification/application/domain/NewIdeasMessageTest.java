package com.banban.ddeulgak.notification.application.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class NewIdeasMessageTest {

  static final LocalDate DATE = LocalDate.of(2026, 12, 29);

  @Test
  void namesFirstIdeaAndCountsTheRest() {
    assertThat(NewIdeasMessage.of(DATE, List.of("동네 러닝 코치 1회권", "두쫀쿠 재고 지도", "MCP 서버 비교 보드")))
        .hasValueSatisfying(message -> {
          assertThat(message.title()).isEqualTo("오늘의 새 아이디어");
          assertThat(message.body()).isEqualTo("동네 러닝 코치 1회권 외 2개의 아이디어가 도착했어요");
          assertThat(message.data()).isEqualTo(Map.of("type", "DAILY_IDEA", "date", "2026-12-29"));
        });
  }

  @Test
  void singleIdeaIsNotFollowedByACount() {
    assertThat(NewIdeasMessage.of(DATE, List.of("두쫀쿠 재고 지도")))
        .hasValueSatisfying(
            message -> assertThat(message.body()).isEqualTo("두쫀쿠 재고 지도 아이디어가 도착했어요"));
  }

  @Test
  void noIdeasMeansNoMessage() {
    assertThat(NewIdeasMessage.of(DATE, List.of())).isEmpty();
  }
}
