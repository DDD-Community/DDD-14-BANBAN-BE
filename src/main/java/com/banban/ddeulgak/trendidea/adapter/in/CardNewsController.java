package com.banban.ddeulgak.trendidea.adapter.in;

import com.banban.ddeulgak.trendidea.adapter.in.TrendIdeaController.CardResponse;
import com.banban.ddeulgak.trendidea.application.port.in.GenerateCardNews;
import com.banban.ddeulgak.trendidea.application.port.in.GenerateCardNews.CardNewsIdea;
import com.banban.ddeulgak.trendidea.application.port.in.GenerateCardNews.Listing;
import com.banban.ddeulgak.trendidea.application.port.in.GenerateCardNews.Slide;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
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
  Listing list(@RequestParam("categoryId") int categoryId) {
    if (categoryId < 1) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "categoryId must be positive");
    }
    return cardNews.list(categoryId);
  }

  @GetMapping("/api/v1/trend-ideas/card-news/detail")
  Response detail(
      @RequestParam("categoryId") int categoryId,
      @RequestParam("date") LocalDate date,
      @RequestParam("rank") int rank) {
    if (categoryId < 1 || rank < 1) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "categoryId and rank must be positive");
    }
    return find(new Request(categoryId, date, rank));
  }

  @PostMapping("/api/v1/trend-ideas/card-news")
  Response find(@Valid @RequestBody Request request) {
    var result =
        cardNews
            .find(request.categoryId(), request.date(), request.rank())
            .orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Trend idea not found"));
    return new Response(
        result.categoryId(),
        result.categoryName(),
        result.date(),
        CardResponse.from(result.card()),
        result.cardNews().title(),
        result.cardNews().slides(),
        result.cardNews().idea() == null ? List.of() : List.of(result.cardNews().idea()));
  }

  record Response(
      int categoryId,
      String categoryName,
      LocalDate date,
      CardResponse card,
      String title,
      List<Slide> slides,
      List<CardNewsIdea> ideas) {}

  record Request(@Positive int categoryId, @NotNull LocalDate date, @Positive int rank) {}
}
