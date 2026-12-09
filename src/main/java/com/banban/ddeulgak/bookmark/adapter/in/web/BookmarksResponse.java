package com.banban.ddeulgak.bookmark.adapter.in.web;

import com.banban.ddeulgak.bookmark.application.port.in.BookmarkResult;
import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas.Card;
import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas.Citation;
import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas.Interest;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

record BookmarksResponse(int count, List<Item> items) {

  static BookmarksResponse from(List<BookmarkResult> results) {
    return new BookmarksResponse(results.size(), results.stream().map(Item::from).toList());
  }

  record Item(
      UUID id,
      Instant savedAt,
      int categoryId,
      String categoryName,
      LocalDate date,
      CardResponse card) {

    static Item from(BookmarkResult result) {
      return new Item(
          result.id(),
          result.savedAt(),
          result.idea().categoryId(),
          result.idea().categoryName(),
          result.idea().date(),
          CardResponse.from(result.idea().card()));
    }
  }

  record CardResponse(
      String keyword,
      long searchVolume,
      long increasePercentage,
      Instant startedAt,
      List<Interest> naverInterest,
      AiAnalysis aiAnalysis,
      List<Citation> sources) {

    static CardResponse from(Card card) {
      return new CardResponse(
          card.keyword(),
          card.searchVolume(),
          card.increasePercentage(),
          card.startedAt(),
          card.naverInterest(),
          new AiAnalysis(
              card.rank(),
              card.background(),
              card.reactions(),
              card.painPoints(),
              card.idea(),
              card.targetCustomer(),
              card.coreFeatures()),
          card.sources());
    }
  }

  record AiAnalysis(
      int rank,
      String background,
      String reactions,
      String painPoints,
      String idea,
      String targetCustomer,
      List<String> coreFeatures) {}
}
