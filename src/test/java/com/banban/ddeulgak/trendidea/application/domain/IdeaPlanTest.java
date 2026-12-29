package com.banban.ddeulgak.trendidea.application.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.banban.ddeulgak.trendidea.application.domain.IdeaDraft.Feature;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class IdeaPlanTest {
  @Test
  void keepsTheMostCoveredThenLatestCardAmongSimilarOnes() {
    var small = candidate("가", TrendCategory.FOOD, 1, 9);
    var older = candidate("나", TrendCategory.FOOD, 2, 1);
    var latest = candidate("다", TrendCategory.FOOD, 2, 2);

    assertThat(
            IdeaPlan.select(
                List.of(small, older, latest), List.of(), List.of(List.of(0, 1, 2)), 35))
        .containsExactly(latest);
  }

  @Test
  void excludesCardsSimilarToRecentOnes() {
    var similar = candidate("가", TrendCategory.FOOD, 3, 1);
    var different = candidate("나", TrendCategory.FOOD, 1, 1);

    assertThat(
            IdeaPlan.select(
                List.of(similar, different), List.of(recent("다")), List.of(List.of(0, 1)), 35))
        .containsExactly(different);
  }

  @Test
  void usesRepeatedKeywordsOnlyWhenThereAreNotEnoughCards() {
    var published = candidate("두쫀 쿠", TrendCategory.FOOD, 3, 1);
    var first = candidate("오메기떡", TrendCategory.FOOD, 2, 1);
    var repeated = candidate("오메기떡", TrendCategory.FOOD, 1, 1);
    var candidates = List.of(published, first, repeated);
    var recent = List.of(recent("두쫀쿠"));

    assertThat(IdeaPlan.select(candidates, recent, List.of(), 1)).containsExactly(first);
    assertThat(IdeaPlan.select(candidates, recent, List.of(), 2)).containsExactly(first, published);
  }

  @Test
  void fillsSevenDaysWithDifferentCategoriesWhenPossible() {
    List<IdeaCandidate> candidates = new ArrayList<>();
    for (var category : TrendCategory.values()) {
      IntStream.range(0, 7)
          .forEach(id -> candidates.add(candidate(category.name() + id, category, 1, id)));
    }
    Collections.shuffle(candidates);

    var plan = IdeaPlan.distribute(candidates, 7);

    assertThat(plan)
        .hasSize(7)
        .allSatisfy(day -> {
          assertThat(day).hasSize(5);
          assertThat(day)
              .extracting(candidate -> candidate.draft().category())
              .doesNotHaveDuplicates();
        });
    assertThat(plan.stream().flatMap(List::stream)).doesNotHaveDuplicates();
  }

  @Test
  void spreadsThirtyCardsAsTwoDaysOfFiveAndFiveDaysOfFour() {
    var candidates =
        IntStream.range(0, 30)
            .mapToObj(id -> candidate("키워드" + id, TrendCategory.ETC, 1, id))
            .toList();

    assertThat(IdeaPlan.distribute(candidates, 7))
        .extracting(List::size)
        .containsExactly(5, 5, 4, 4, 4, 4, 4);
  }

  @Test
  void fillsRemainingPlacesByPriorityWhenCategoriesAreSkewed() {
    var sports = candidate("스포츠", TrendCategory.SPORTS, 1, 1);
    var etc =
        IntStream.rangeClosed(1, 6)
            .mapToObj(count -> candidate("기타" + count, TrendCategory.ETC, count, 1))
            .toList();
    var candidates = new ArrayList<>(etc);
    candidates.add(sports);

    assertThat(IdeaPlan.distribute(candidates, 1))
        .containsExactly(List.of(etc.get(5), sports, etc.get(4), etc.get(3), etc.get(2)));
  }

  @Test
  void leavesDaysEmptyWithoutCards() {
    assertThat(IdeaPlan.distribute(List.of(), 2)).containsExactly(List.of(), List.of());
  }

  private RecentIdeaCard recent(String keyword) {
    return new RecentIdeaCard(keyword, "이름", "불편", "해결");
  }

  private IdeaCandidate candidate(String keyword, TrendCategory category, int count, int second) {
    var draft =
        new IdeaDraft(
            category,
            keyword,
            "설명",
            "질문?",
            "이름",
            "현황",
            List.of(1),
            "사람",
            "불편",
            List.of(1),
            "해결",
            List.of(new Feature("가", "나"), new Feature("다", "라")));
    var articles =
        IntStream.range(0, count)
            .mapToObj(id ->
                new Article(
                    "https://example.com/" + keyword + id,
                    "언론사",
                    "제목",
                    "앞부분",
                    Instant.ofEpochSecond(second),
                    null))
            .toList();
    return new IdeaCandidate(draft, articles);
  }
}
