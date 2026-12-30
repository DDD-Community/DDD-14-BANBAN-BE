package com.banban.ddeulgak.trendidea.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.banban.ddeulgak.trendidea.application.port.in.GenerateCardNews.CardNews;
import com.banban.ddeulgak.trendidea.application.port.in.GenerateCardNews.RecentIdea;
import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas;
import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas.Card;
import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas.Response;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class CardNewsServiceTest {
  private static final LocalDate TODAY = LocalDate.of(2026, 12, 30);

  private final TrendIdeas trends = mock();
  private final CardNewsService service = new CardNewsService(trends);

  @Test
  void returnsRecentThreeDaysNewestFirst() {
    when(trends.find(TODAY)).thenReturn(List.of(response(TODAY, 2, "LEGACY")));
    when(trends.find(TODAY.minusDays(1)))
        .thenReturn(List.of(response(TODAY.minusDays(1), 3, "MEME_TREND")));
    when(trends.find(TODAY.minusDays(2)))
        .thenReturn(List.of(response(TODAY.minusDays(2), 1, "LEGACY")));
    when(trends.find(TODAY.minusDays(3)))
        .thenReturn(List.of(response(TODAY.minusDays(3), 1, "LEGACY")));

    assertThat(service.recent(TODAY))
        .extracting(RecentIdea::date, RecentIdea::rank)
        .containsExactly(tuple(TODAY, 1), tuple(TODAY, 2), tuple(TODAY.minusDays(2), 1));
  }

  @Test
  void returnsAtMostFifteenIdeas() {
    when(trends.find(TODAY)).thenReturn(List.of(response(TODAY, 20, "LEGACY")));

    assertThat(service.recent(TODAY)).hasSize(15);
  }

  private static Response response(LocalDate date, int count, String ideaType) {
    var cards = IntStream.rangeClosed(1, count).mapToObj(CardNewsServiceTest::card).toList();
    return new Response(99, "Etc", date, cards, ideaType);
  }

  private static Card card(int rank) {
    return new Card(
        rank,
        "키워드",
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        "해결",
        null,
        List.of(),
        List.of(),
        new CardNews("이름", List.of(), null),
        null);
  }
}
