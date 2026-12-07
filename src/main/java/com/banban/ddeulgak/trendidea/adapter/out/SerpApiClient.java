package com.banban.ddeulgak.trendidea.adapter.out;

import com.banban.ddeulgak.trendidea.application.domain.TrendEvidence.Category;
import com.banban.ddeulgak.trendidea.application.domain.TrendEvidence.Trend;
import com.banban.ddeulgak.trendidea.application.port.out.TrendingSearches;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

@Component
class SerpApiClient implements TrendingSearches {
  private final RestClient client;
  private final String apiKey;

  SerpApiClient(
      @Value("${trend-ideas.serpapi-base-url}") String baseUrl,
      @Value("${trend-ideas.serpapi-key}") String apiKey) {
    this.client = TrendHttp.client(baseUrl, Duration.ofSeconds(30));
    this.apiKey = apiKey;
  }

  @Override
  public List<Trend> koreanTrends() {
    JsonNode response =
        TrendHttp.request(
            "SerpApi",
            () ->
                client
                    .get()
                    .uri(
                        "/search.json?engine=google_trends_trending_now&geo=KR&hours=24&api_key={key}",
                        apiKey)
                    .retrieve()
                    .body(JsonNode.class));
    List<Trend> trends = new ArrayList<>();
    for (JsonNode item : TrendHttp.array(response, "trending_searches", "SerpApi")) {
      String keyword = item.path("query").asText("").strip();
      if (keyword.isEmpty()
          || !item.path("start_timestamp").isIntegralNumber()
          || !item.path("search_volume").isIntegralNumber()
          || !item.path("increase_percentage").isIntegralNumber()) {
        continue;
      }
      List<Category> categories = new ArrayList<>();
      for (JsonNode category : item.path("categories")) {
        int id = category.path("id").asInt(-1);
        if (id > 0) {
          categories.add(new Category(id, category.path("name").asText("")));
        }
      }
      trends.add(
          new Trend(
              keyword,
              item.path("search_volume").asLong(),
              item.path("increase_percentage").asLong(),
              Instant.ofEpochSecond(item.path("start_timestamp").asLong()),
              List.copyOf(categories)));
    }
    return trends;
  }
}
