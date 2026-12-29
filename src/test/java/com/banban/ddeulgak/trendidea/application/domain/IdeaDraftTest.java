package com.banban.ddeulgak.trendidea.application.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.banban.ddeulgak.trendidea.application.domain.IdeaDraft.Feature;
import com.banban.ddeulgak.trendidea.application.domain.IdeaDraft.LongField;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class IdeaDraftTest {
  @Test
  void acceptsTextsAtTheLimit() {
    assertThat(draft("가".repeat(18), "나".repeat(12)).longFields()).isEmpty();
  }

  @Test
  void findsAndReplacesOnlyTextsOverTheLimit() {
    var draft = draft("가".repeat(19), "나".repeat(13));

    assertThat(draft.longFields())
        .containsExactly(
            new LongField("hook", "가".repeat(19), 18),
            new LongField("features[1].name", "나".repeat(13), 12));
    var shortened = draft.replace(Map.of("hook", "짧은 질문?", "features[1].name", "짧은 이름"));
    assertThat(shortened).isEqualTo(draft("짧은 질문?", "짧은 이름"));
  }

  private IdeaDraft draft(String hook, String featureName) {
    return new IdeaDraft(
        TrendCategory.ETC,
        "키워드",
        "설명이에요.",
        hook,
        "이름",
        "현황이에요.",
        List.of(1),
        "사람",
        "불편해요.",
        List.of(1),
        "해결돼요.",
        List.of(new Feature("기능", "할 수 있어요"), new Feature(featureName, "할 수 있어요")));
  }
}
