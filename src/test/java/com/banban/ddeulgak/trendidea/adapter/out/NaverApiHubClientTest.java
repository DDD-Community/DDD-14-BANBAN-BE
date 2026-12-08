package com.banban.ddeulgak.trendidea.adapter.out;

import static org.assertj.core.api.Assertions.assertThat;

import com.banban.ddeulgak.trendidea.application.domain.TrendEvidence.Interest;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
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
}
