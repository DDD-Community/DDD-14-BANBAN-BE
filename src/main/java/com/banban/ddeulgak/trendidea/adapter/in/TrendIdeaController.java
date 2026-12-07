package com.banban.ddeulgak.trendidea.adapter.in;

import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas;
import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas.Response;
import org.springframework.http.HttpStatus;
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
  Response latest(@RequestParam("categoryId") int categoryId) {
    if (categoryId < 1) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "categoryId must be positive");
    }
    return trendIdeas.latest(categoryId);
  }
}
