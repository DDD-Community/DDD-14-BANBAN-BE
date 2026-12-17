package com.banban.ddeulgak.trendidea.adapter.out;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Component
class TrendOpenAiClient {
  private final RestClient client;
  private final JsonMapper json;
  private final String apiKey;
  private final String model;

  TrendOpenAiClient(
      JsonMapper json,
      @Value("${trend-ideas.openai-base-url}") String baseUrl,
      @Value("${trend-ideas.openai-key}") String apiKey,
      @Value("${trend-ideas.openai-model}") String model) {
    this.json = json;
    this.client = TrendHttp.client(baseUrl, Duration.ofMinutes(10));
    this.apiKey = apiKey;
    this.model = model;
  }

  String complete(String prompt, String input, Map<String, ?> responseFormat) {
    var body =
        Map.of(
            "model",
            model,
            "response_format",
            responseFormat,
            "messages",
            List.of(
                Map.of("role", "system", "content", prompt),
                Map.of("role", "user", "content", input)));
    ResponseEntity<byte[]> response =
        TrendHttp.request(
            "OpenAI",
            () -> {
              try {
                return client
                    .post()
                    .uri("/v1/chat/completions")
                    .headers(headers -> headers.setBearerAuth(apiKey))
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .toEntity(byte[].class);
              } catch (RestClientResponseException exception) {
                throw httpError(exception);
              }
            });
    String request = requestId(response.getHeaders());
    JsonNode payload;
    try {
      byte[] bytes = response.getBody();
      if (bytes == null || bytes.length == 0) {
        throw new IllegalStateException("OpenAI returned an empty response (" + request + ")");
      }
      payload = json.readTree(bytes);
    } catch (JacksonException exception) {
      throw new IllegalStateException("OpenAI returned invalid response JSON (" + request + ")");
    }
    if (payload.path("error").isObject()) {
      throw new IllegalStateException(
          "OpenAI HTTP "
              + response.getStatusCode().value()
              + " ("
              + request
              + ", "
              + errorDetails(payload.path("error"))
              + ")");
    }
    JsonNode choice = payload.path("choices").path(0);
    String content = choice.path("message").path("content").asText("");
    JsonNode refusal = choice.path("message").path("refusal");
    if (refusal.isString()) {
      throw new IllegalStateException(
          "OpenAI refused to generate the completion ("
              + request
              + ", reason="
              + safe(refusal.asText())
              + ")");
    }
    String reason = choice.path("finish_reason").asText("missing");
    if (!"stop".equals(reason) || content.isBlank()) {
      throw new IllegalStateException(
          "OpenAI returned an incomplete completion ("
              + request
              + ", finish_reason="
              + safe(reason)
              + ", empty_content="
              + content.isBlank()
              + ")");
    }
    return content;
  }

  private IllegalStateException httpError(RestClientResponseException exception) {
    String status = "OpenAI HTTP " + exception.getStatusCode().value();
    String request = requestId(exception.getResponseHeaders());
    try {
      JsonNode payload = json.readTree(exception.getResponseBodyAsByteArray());
      if (payload != null && payload.path("error").isObject()) {
        return new IllegalStateException(
            status + " (" + request + ", " + errorDetails(payload.path("error")) + ")");
      }
    } catch (JacksonException ignored) {
      // An intermediary can return a non-JSON HTTP error.
    }
    return new IllegalStateException(status + " (" + request + ", no structured error details)");
  }

  private String errorDetails(JsonNode error) {
    return "type="
        + safe(error.path("type").asText(null))
        + ", code="
        + safe(error.path("code").asText(null))
        + ", param="
        + safe(error.path("param").asText(null))
        + ", message="
        + safe(error.path("message").asText(null));
  }

  private String requestId(HttpHeaders headers) {
    return "request_id=" + safe(headers == null ? null : headers.getFirst("x-request-id"));
  }

  private String safe(String value) {
    return TrendHttp.logValue(value, apiKey);
  }
}
