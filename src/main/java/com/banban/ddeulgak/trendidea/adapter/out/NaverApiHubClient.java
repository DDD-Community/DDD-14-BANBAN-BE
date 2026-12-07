package com.banban.ddeulgak.trendidea.adapter.out;

import com.banban.ddeulgak.trendidea.application.domain.TrendEvidence.Interest;
import com.banban.ddeulgak.trendidea.application.domain.TrendEvidence.Source;
import com.banban.ddeulgak.trendidea.application.port.out.NaverEvidence;
import java.net.URI;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.HtmlUtils;
import tools.jackson.databind.JsonNode;

@Component
class NaverApiHubClient implements NaverEvidence {
  private final RestClient client;
  private final String clientId;
  private final String clientSecret;

  NaverApiHubClient(
      @Value("${trend-ideas.naver-base-url}") String baseUrl,
      @Value("${trend-ideas.naver-client-id}") String clientId,
      @Value("${trend-ideas.naver-client-secret}") String clientSecret) {
    this.client = TrendHttp.client(baseUrl, Duration.ofSeconds(15));
    this.clientId = clientId;
    this.clientSecret = clientSecret;
  }

  @Override
  public Map<String, List<Interest>> interest(List<String> keywords, LocalDate endDate) {
    LocalDate startDate = endDate.minusDays(6);
    var groups =
        keywords.stream()
            .map(keyword -> Map.of("groupName", keyword, "keywords", List.of(keyword)))
            .toList();
    var body =
        Map.of(
            "startDate",
            startDate.toString(),
            "endDate",
            endDate.toString(),
            "timeUnit",
            "date",
            "keywordGroups",
            groups);
    JsonNode response =
        TrendHttp.request(
            "NAVER Search Trend",
            () ->
                client
                    .post()
                    .uri("/search-trend/v1/search")
                    .contentType(MediaType.APPLICATION_JSON)
                    .headers(this::authenticate)
                    .body(body)
                    .retrieve()
                    .body(JsonNode.class));

    Map<String, List<Interest>> result = new HashMap<>();
    for (JsonNode group : TrendHttp.array(response, "results", "NAVER Search Trend")) {
      List<Interest> points = new ArrayList<>();
      for (JsonNode point : TrendHttp.array(group, "data", "NAVER Search Trend")) {
        points.add(
            new Interest(
                LocalDate.parse(point.path("period").asText()), point.path("ratio").asDouble()));
      }
      result.put(group.path("title").asText(), List.copyOf(points));
    }
    return result;
  }

  @Override
  public List<Source> sources(String keyword) {
    List<Source> sources = new ArrayList<>();
    Set<String> seenUrls = new HashSet<>();
    Set<List<String>> seenContent = new HashSet<>();
    for (String type : List.of("news", "blog", "cafearticle")) {
      JsonNode response =
          TrendHttp.request(
              "NAVER " + type,
              () ->
                  client
                      .get()
                      .uri("/search/v1/{type}?query={keyword}&display=5&sort=sim", type, keyword)
                      .headers(this::authenticate)
                      .retrieve()
                      .body(JsonNode.class));
      for (JsonNode item : TrendHttp.array(response, "items", "NAVER " + type)) {
        String title = plainText(item.path("title").asText(""));
        String excerpt = plainText(item.path("description").asText(""));
        String url = normalizeUrl(item.path("originallink").asText(""));
        if (url.isEmpty()) {
          url = normalizeUrl(item.path("link").asText(""));
        }
        if (title.isEmpty() || url.isEmpty()) {
          continue;
        }
        List<String> content =
            List.of(title.toLowerCase(Locale.ROOT), excerpt.toLowerCase(Locale.ROOT));
        if (seenUrls.contains(url) || seenContent.contains(content)) {
          continue;
        }
        seenUrls.add(url);
        seenContent.add(content);
        sources.add(new Source(type, title, excerpt, url));
      }
    }
    return List.copyOf(sources);
  }

  private void authenticate(HttpHeaders headers) {
    headers.set("X-NCP-APIGW-API-KEY-ID", clientId);
    headers.set("X-NCP-APIGW-API-KEY", clientSecret);
  }

  private String plainText(String html) {
    return HtmlUtils.htmlUnescape(html.replaceAll("<[^>]*>", ""))
        .replaceAll("[\\s\\p{Z}]+", " ")
        .strip();
  }

  private String normalizeUrl(String raw) {
    try {
      URI uri = URI.create(raw.strip().split("#", 2)[0]).normalize();
      if (uri.getHost() != null
          && uri.getUserInfo() == null
          && ("https".equalsIgnoreCase(uri.getScheme())
              || "http".equalsIgnoreCase(uri.getScheme()))) {
        return uri.toASCIIString();
      }
    } catch (IllegalArgumentException ignored) {
      // 검색 결과에 잘못된 URL이 들어 있으면 출처에서 제외한다.
    }
    return "";
  }
}
