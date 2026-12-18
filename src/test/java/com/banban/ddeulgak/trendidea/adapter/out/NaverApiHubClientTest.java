package com.banban.ddeulgak.trendidea.adapter.out;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.banban.ddeulgak.trendidea.application.domain.TrendEvidence.Interest;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import tools.jackson.databind.json.JsonMapper;

class NaverApiHubClientTest {
  @Test
  void readsSearchTrendJsonServedAsPlainText() throws Exception {
    LocalDate date = LocalDate.of(2026, 12, 7);
    HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext(
        "/search-trend/v1/search",
        exchange -> {
          try (exchange) {
            byte[] body =
                """
                {"results":[{"title":"갤럭시","data":[{"period":"2026-12-07","ratio":100}]}]}
                """
                    .getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "text/plain");
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
          }
        });
    server.start();
    try {
      var client =
          new NaverApiHubClient(
              new JsonMapper(),
              "http://127.0.0.1:" + server.getAddress().getPort(),
              "test-id",
              "test-secret");
      assertThat(client.interest(List.of("갤럭시"), date))
          .containsEntry("갤럭시", List.of(new Interest(date, 100)));
    } finally {
      server.stop(0);
    }
  }

  @Test
  void requestsTenResultsPerCardSourceTypeAndTwentyPerSupplementSourceType() throws Exception {
    var requests = new ConcurrentLinkedQueue<String>();
    HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext(
        "/search/v1/",
        exchange -> {
          try (exchange) {
            requests.add(exchange.getRequestURI().toString());
            byte[] body = "{\"items\":[]}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
          }
        });
    server.start();
    try {
      var client =
          new NaverApiHubClient(
              new JsonMapper(),
              "http://127.0.0.1:" + server.getAddress().getPort(),
              "test-id",
              "test-secret");
      client.sources("fashion");
      assertThat(requests)
          .containsExactly(
              "/search/v1/news?query=fashion&display=10&sort=sim&start=1",
              "/search/v1/blog?query=fashion&display=10&sort=sim&start=1",
              "/search/v1/cafearticle?query=fashion&display=10&sort=sim&start=1");
      requests.clear();

      client.supplementSources("fashion");
      assertThat(requests)
          .containsExactly(
              "/search/v1/news?query=fashion&display=20&sort=sim&start=1",
              "/search/v1/blog?query=fashion&display=20&sort=sim&start=1",
              "/search/v1/cafearticle?query=fashion&display=20&sort=sim&start=1");
    } finally {
      server.stop(0);
    }
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      textBlock =
          """
          400 | {"errId":"bad-group","errMsg":"Invalid keywordGroups test-secret","body":"request-body-content"} | errId=bad-group | errMsg=Invalid keywordGroups
          400 | {"errorCode":"SE02","errorMessage":"Invalid keywordGroups test-secret"} | code=SE02 | message=Invalid keywordGroups
          403 | {"error":{"errorCode":"200","message":"Invalid keywordGroups test-secret","details":"Gateway details"}} | code=200 | message=Invalid keywordGroups
          200 | {"errId":"bad-group","errMsg":"Invalid keywordGroups test-secret"} | errId=bad-group | errMsg=Invalid keywordGroups
          """)
  void reportsProviderErrorDetailsWithoutEchoingRequestBodyOrCredentials(
      int status, String response, String code, String message) throws Exception {
    HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext(
        "/search-trend/v1/search",
        exchange -> {
          try (exchange) {
            byte[] body = response.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, body.length);
            exchange.getResponseBody().write(body);
          }
        });
    server.start();
    try {
      var client =
          new NaverApiHubClient(
              new JsonMapper(),
              "http://127.0.0.1:" + server.getAddress().getPort(),
              "test-id",
              "test-secret");
      assertThatThrownBy(() -> client.interest(List.of("갤럭시"), LocalDate.of(2026, 12, 7)))
          .isInstanceOf(IllegalStateException.class)
          .hasMessageContaining("NAVER Search Trend HTTP " + status)
          .hasMessageContaining(code)
          .hasMessageContaining(message + " [redacted]")
          .hasMessageNotContaining("test-secret")
          .hasMessageNotContaining("request-body-content");
    } finally {
      server.stop(0);
    }
  }
}
