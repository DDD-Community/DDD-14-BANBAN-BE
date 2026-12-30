package com.banban.ddeulgak.trendidea.adapter.in;

import com.banban.ddeulgak.trendidea.adapter.in.TrendIdeaController.CardResponse;
import com.banban.ddeulgak.trendidea.application.port.in.GenerateCardNews;
import com.banban.ddeulgak.trendidea.application.port.in.GenerateCardNews.CardNewsIdea;
import com.banban.ddeulgak.trendidea.application.port.in.GenerateCardNews.Listing;
import com.banban.ddeulgak.trendidea.application.port.in.GenerateCardNews.RecentIdea;
import com.banban.ddeulgak.trendidea.application.port.in.GenerateCardNews.Slide;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
class CardNewsController {
  private final GenerateCardNews cardNews;

  CardNewsController(GenerateCardNews cardNews) {
    this.cardNews = cardNews;
  }

  @GetMapping("/api/v1/trend-ideas/card-news")
  @Operation(
      summary = "카드뉴스 목록 조회",
      description = "선택한 카테고리의 최신 저장 카드 요약을 순위순으로 반환합니다. 저장 결과가 없으면 빈 목록을 반환합니다.")
  Listing list(
      @Parameter(description = "카테고리 ID", example = "18") @RequestParam("categoryId")
          int categoryId) {
    if (categoryId < 1) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "categoryId must be positive");
    }
    return cardNews.list(categoryId);
  }

  @GetMapping("/api/v1/trend-ideas/card-news/recent")
  @Operation(summary = "홈 아이디어 조회", description = "오늘을 포함한 최근 3일의 아이디어를 최신순으로 최대 15개 반환합니다.")
  RecentResponse recent() {
    return new RecentResponse(cardNews.recent(LocalDate.now(ZoneId.of("Asia/Seoul"))));
  }

  @GetMapping("/api/v1/trend-ideas/card-news/detail")
  @Operation(
      summary = "카드뉴스 상세 조회",
      description =
          "목록에서 받은 카테고리 ID, 기준일, 순위로 저장된 카드 한 건을 조회합니다. 원본 트렌드 카드와 카드뉴스 문구를 반환하며, 조회 시 GPT를 호출하지 않습니다.")
  Response detail(
      @Parameter(description = "목록 응답의 카테고리 ID", example = "18") @RequestParam("categoryId")
          int categoryId,
      @Parameter(description = "목록 응답의 배치 기준일(KST)", example = "2026-12-15") @RequestParam("date")
          LocalDate date,
      @Parameter(description = "선택한 카드의 순위", example = "1") @RequestParam("rank") int rank) {
    if (categoryId < 1 || rank < 1) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "categoryId and rank must be positive");
    }
    var result =
        cardNews
            .find(categoryId, date, rank)
            .orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Trend idea not found"));
    return new Response(
        result.categoryId(),
        result.categoryName(),
        result.date(),
        CardResponse.from(result.card()),
        result.cardNews().title(),
        result.imageUrl(),
        result.cardNews().slides(),
        result.cardNews().idea() == null ? List.of() : List.of(result.cardNews().idea()));
  }

  record RecentResponse(List<RecentIdea> ideas) {}

  record Response(
      int categoryId,
      String categoryName,
      LocalDate date,
      CardResponse card,
      String title,
      String imageUrl,
      List<Slide> slides,
      List<CardNewsIdea> ideas) {}
}
