package com.banban.ddeulgak.trendidea.adapter.out;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import tools.jackson.databind.json.JsonMapper;

class TrendOpenAiClientTest {
  @ParameterizedTest
  @CsvSource({
    "400, invalid_request_error, invalid_schema, response_format",
    "401, invalid_request_error, invalid_api_key, api_key",
    "429, insufficient_quota, insufficient_quota, quota",
    "500, server_error, server_error, service",
    "200, invalid_request_error, invalid_schema, response_format"
  })
  void preservesStructuredErrorDetailsAndRequestId(
      int status, String type, String code, String param) throws Exception {
    HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext(
        "/v1/chat/completions",
        exchange -> {
          try (exchange) {
            byte[] response =
                """
                {"error":{"type":"%s","code":"%s","param":"%s","message":"Provider detail test-key"}}
                """
                    .formatted(type, code, param)
                    .getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.getResponseHeaders().set("x-request-id", "req-test");
            exchange.sendResponseHeaders(status, response.length);
            exchange.getResponseBody().write(response);
          }
        });
    server.start();
    try {
      var client =
          new TrendOpenAiClient(
              new JsonMapper(),
              "http://127.0.0.1:" + server.getAddress().getPort(),
              "test-key",
              "test-model");
      assertThatThrownBy(() -> client.complete("prompt", "input", Map.of()))
          .isInstanceOf(IllegalStateException.class)
          .hasMessageContaining("OpenAI HTTP " + status)
          .hasMessageContaining("request_id=req-test")
          .hasMessageContaining("type=" + type)
          .hasMessageContaining("code=" + code)
          .hasMessageContaining("param=" + param)
          .hasMessageContaining("Provider detail [redacted]")
          .hasMessageNotContaining("test-key");
    } finally {
      server.stop(0);
    }
  }
}
