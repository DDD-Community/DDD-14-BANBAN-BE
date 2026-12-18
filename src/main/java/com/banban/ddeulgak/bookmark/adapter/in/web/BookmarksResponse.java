package com.banban.ddeulgak.bookmark.adapter.in.web;

import com.banban.ddeulgak.bookmark.application.port.in.BookmarkResult;
import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas.Card;
import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas.Citation;
import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas.Interest;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

record BookmarksResponse(
    @Schema(description = "저장한 아이디어 수", example = "1") int count,
    @Schema(description = "저장한 아이디어 (최근 저장 순)") List<Item> items) {

  static BookmarksResponse from(List<BookmarkResult> results) {
    return new BookmarksResponse(results.size(), results.stream().map(Item::from).toList());
  }

  record Item(
      @Schema(description = "보관함 ID", example = "0193a5b2-7c4e-7d21-9f3a-2b8c4e6d1f0a") UUID id,
      @Schema(description = "저장 시각", example = "2026-12-01T12:00:00Z") Instant savedAt,
      @Schema(description = "트렌드 아이디어 카테고리 ID", example = "18") int categoryId,
      @Schema(description = "카테고리 이름", example = "Technology") String categoryName,
      @Schema(description = "트렌드 아이디어 날짜", example = "2026-12-01") LocalDate date,
      @Schema(description = "아이디어 카드 (trend-ideas 카드와 같은 형식)") CardResponse card) {

    static Item from(BookmarkResult result) {
      return new Item(
          result.id(),
          result.savedAt(),
          result.idea().categoryId(),
          result.idea().categoryName(),
          result.idea().date(),
          CardResponse.from(result.idea().card(), result.idea().date()));
    }
  }

  record CardResponse(
      String keyword,
      Long searchVolume,
      Long increasePercentage,
      Instant startedAt,
      List<Interest> naverInterest,
      AiAnalysis aiAnalysis,
      List<Citation> sources) {

    static CardResponse from(Card card, LocalDate date) {
      return new CardResponse(
          card.keyword(),
          card.searchVolume(),
          card.naverIncreasePercentage(date),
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
