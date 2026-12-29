package com.banban.ddeulgak.trendidea.adapter.out;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sun.net.httpserver.HttpServer;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.json.JsonMapper;

class TrendGeminiClientTest {
  @ParameterizedTest
  @ValueSource(strings = {"supplement_keywords", "trend_idea_rankings"})
  void sendsGeminiStructuredRequestAndReportsTruncatedCompletion(String schemaName)
      throws Exception {
    var requestBody = new AtomicReference<String>();
    var authorization = new AtomicReference<String>();
    HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext(
        "/v1beta/openai/chat/completions",
        exchange -> {
          try (exchange) {
            authorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
            requestBody.set(
                new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] response =
                """
                {"model":"test-model-version","usage":{"prompt_tokens":1000,"completion_tokens":300,"total_tokens":1300,
                "completion_tokens_details":{"reasoning_tokens":50}},
                "choices":[{"finish_reason":"length","message":{"content":"partial-content"}}]}
                """
                    .getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.getResponseHeaders().set("x-goog-request-id", "req-length");
            exchange.sendResponseHeaders(200, response.length);
            exchange.getResponseBody().write(response);
          }
        });
    server.start();
    try {
      var client =
          new TrendGeminiClient(
              new JsonMapper(),
              new GeminiProperties(
                  "http://127.0.0.1:" + server.getAddress().getPort(),
                  "test-key",
                  "gemini-3.5-flash-lite",
                  BigDecimal.ZERO,
                  BigDecimal.ZERO));
      var responseFormat =
          Map.of(
              "type",
              "json_schema",
              "json_schema",
              Map.of("name", schemaName, "schema", Map.of("type", "object")));
      assertThatThrownBy(() -> client.complete("prompt", "input", responseFormat))
          .hasMessageContaining(
              "request_id=req-length",
              "finish_reason=length",
              "model=test-model-version",
              "prompt_tokens=1000",
              "completion_tokens=300",
              "total_tokens=1300",
              "reasoning_tokens=50")
          .hasMessageNotContaining("partial-content");
      var request = new JsonMapper().readTree(requestBody.get());
      assertThat(authorization.get()).isEqualTo("Bearer test-key");
      assertThat(request.path("model").asString()).isEqualTo("gemini-3.5-flash-lite");
      assertThat(request.path("response_format").path("json_schema").path("name").asString())
          .isEqualTo(schemaName);
    } finally {
      server.stop(0);
    }
  }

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
        "/v1beta/openai/chat/completions",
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
          new TrendGeminiClient(
              new JsonMapper(),
              new GeminiProperties(
                  "http://127.0.0.1:" + server.getAddress().getPort(),
                  "test-key",
                  "gemini-3.5-flash-lite",
                  BigDecimal.ZERO,
                  BigDecimal.ZERO));
      assertThatThrownBy(() -> client.complete("prompt", "input", Map.of()))
          .isInstanceOf(IllegalStateException.class)
          .hasMessageContaining("Gemini HTTP " + status)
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
