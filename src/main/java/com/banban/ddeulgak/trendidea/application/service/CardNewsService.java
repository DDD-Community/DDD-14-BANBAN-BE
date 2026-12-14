package com.banban.ddeulgak.trendidea.application.service;

import com.banban.ddeulgak.trendidea.application.port.in.GenerateCardNews;
import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
class CardNewsService implements GenerateCardNews {
  private final TrendIdeas trends;

  CardNewsService(TrendIdeas trends) {
    this.trends = trends;
  }

  @Override
  public Listing list(int categoryId) {
    var snapshot = trends.latest(categoryId);
    var cards =
        snapshot.cards().stream()
            .map(card -> {
              CardNews news = cardNews(card);
              var idea = news.idea();
              return new Summary(
                  card.rank(),
                  card.keyword(),
                  news.title(),
                  idea == null ? null : idea.image_key(),
                  idea == null ? null : idea.hook());
            })
            .toList();
    return new Listing(snapshot.categoryId(), snapshot.categoryName(), snapshot.date(), cards);
  }

  @Override
  public Optional<Result> find(int categoryId, LocalDate date, int rank) {
    return trends
        .find(categoryId, date)
        .flatMap(snapshot ->
            snapshot.cards().stream()
                .filter(card -> card.rank() == rank)
                .findFirst()
                .map(card ->
                    new Result(
                        snapshot.categoryId(),
                        snapshot.categoryName(),
                        snapshot.date(),
                        card,
                        cardNews(card))));
  }

  private CardNews cardNews(TrendIdeas.Card card) {
    if (card.cardNews() != null) {
      return card.cardNews();
    }
    return new CardNews(
        card.keyword(),
        List.of(
            new Slide("급상승 배경", card.background()),
            new Slide("사용자 문제", card.painPoints()),
            new Slide("창업 아이디어", card.idea())),
        null);
  }
}
