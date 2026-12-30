package com.banban.ddeulgak.trendidea.application.service;

import com.banban.ddeulgak.trendidea.application.domain.TrendCategory;
import com.banban.ddeulgak.trendidea.application.port.in.GenerateCardNews;
import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import org.springframework.stereotype.Service;

@Service
class CardNewsService implements GenerateCardNews {
  private static final int RECENT_DAYS = 3;
  private static final int RECENT_COUNT = 15;

  private final TrendIdeas trends;

  CardNewsService(TrendIdeas trends) {
    this.trends = trends;
  }

  @Override
  public Listing list(int categoryId) {
    var snapshot = trends.latest(categoryId);
    var category = TrendCategory.find(categoryId);
    String imageKey = category.map(TrendCategory::name).orElse(null);
    String imageUrl = category.map(TrendCategory::imageUrl).orElse(null);
    var cards =
        snapshot.cards().stream()
            .map(card -> {
              CardNews news = cardNews(card);
              var idea = news.idea();
              return new Summary(
                  card.rank(),
                  card.keyword(),
                  news.title(),
                  imageKey,
                  imageUrl,
                  idea == null ? null : idea.hook(),
                  card.keywordSource());
            })
            .toList();
    return new Listing(snapshot.categoryId(), snapshot.categoryName(), snapshot.date(), cards);
  }

  @Override
  public List<RecentIdea> recent(LocalDate today) {
    return IntStream.range(0, RECENT_DAYS)
        .mapToObj(today::minusDays)
        .flatMap(date -> trends.find(date).stream())
        .filter(snapshot -> "LEGACY".equals(snapshot.ideaType()))
        .flatMap(snapshot -> snapshot.cards().stream().map(card -> recentIdea(snapshot, card)))
        .limit(RECENT_COUNT)
        .toList();
  }

  private static RecentIdea recentIdea(TrendIdeas.Response snapshot, TrendIdeas.Card card) {
    return new RecentIdea(
        snapshot.categoryId(),
        snapshot.categoryName(),
        snapshot.date(),
        card.rank(),
        card.keyword(),
        card.cardNews().title(),
        card.idea());
  }

  @Override
  public Optional<Result> find(int categoryId, LocalDate date, int rank) {
    var category = TrendCategory.find(categoryId);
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
                        cardNews(card, category.map(TrendCategory::name).orElse(null)),
                        category.map(TrendCategory::imageUrl).orElse(null))));
  }

  private CardNews cardNews(TrendIdeas.Card card, String imageKey) {
    CardNews news = cardNews(card);
    return news.idea() == null
        ? news
        : new CardNews(news.title(), news.slides(), news.idea().withImageKey(imageKey));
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
