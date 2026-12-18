package com.banban.ddeulgak.trendidea.adapter.in;

import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas;
import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas.Card;
import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas.Citation;
import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas.Interest;
import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas.PopularKeywords;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
class TrendIdeaController {
  private final TrendIdeas trendIdeas;

  TrendIdeaController(TrendIdeas trendIdeas) {
    this.trendIdeas = trendIdeas;
  }

  @GetMapping("/api/v1/trend-ideas")
  TrendIdeasResponse latest(
      @io.swagger.v3.oas.annotations.Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt,
      @RequestParam("categoryId") int categoryId) {
    if (categoryId < 1) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "categoryId must be positive");
    }
    var result = trendIdeas.latest(UUID.fromString(jwt.getSubject()), categoryId);
    return new TrendIdeasResponse(
        result.categoryId(),
        result.categoryName(),
        result.date(),
        result.cards().stream().map(card -> CardResponse.from(card, result.date())).toList());
  }

  @GetMapping("/api/v1/trend-ideas/popular-keywords")
  PopularKeywords popularKeywords() {
    return trendIdeas.popularKeywords();
  }

  record TrendIdeasResponse(
      int categoryId, String categoryName, LocalDate date, List<CardResponse> cards) {}

  record CardResponse(
      String keyword,
      Long searchVolume,
      @io.swagger.v3.oas.annotations.media.Schema(description = "네이버 상대 검색 관심도의 전일 대비 변화율(%)")
          Long increasePercentage,
      Instant startedAt,
      List<Interest> naverInterest,
      AiAnalysis aiAnalysis,
      List<Citation> sources,
      String keywordSource) {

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
          card.sources(),
          card.keywordSource());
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
