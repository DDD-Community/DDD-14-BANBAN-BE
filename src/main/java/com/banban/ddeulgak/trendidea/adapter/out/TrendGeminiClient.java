package com.banban.ddeulgak.trendidea.adapter.out;

import java.time.Duration;
import java.util.HashMap;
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
class TrendGeminiClient {
  private final RestClient client;
  private final JsonMapper json;
  private final String apiKey;
  private final String model;

  TrendGeminiClient(
      JsonMapper json,
      @Value("${trend-ideas.gemini-base-url}") String baseUrl,
      @Value("${trend-ideas.gemini-key}") String apiKey,
      @Value("${trend-ideas.gemini-model}") String model) {
    this.json = json;
    this.client = TrendHttp.client(baseUrl, Duration.ofMinutes(10));
    this.apiKey = apiKey;
    this.model = model;
  }

  record Completion(
      String content, String response, String model, int promptTokens, int outputTokens) {}

  static class UnusableCompletionException extends IllegalStateException {
    private final transient Completion completion;

    UnusableCompletionException(Completion completion, String message) {
      super(message);
      this.completion = completion;
    }

    Completion completion() {
      return completion;
    }
  }

  String complete(String prompt, String input, Map<String, ?> responseFormat) {
    return exchange(prompt, input, responseFormat).content();
  }

  Completion exchange(String prompt, String input, Map<String, ?> responseFormat) {
    return exchange(prompt, input, responseFormat, null);
  }

  Completion exchange(
      String prompt, String input, Map<String, ?> responseFormat, Integer maxTokens) {
    if (apiKey.isBlank()) {
      throw new IllegalStateException("Gemini API key is missing (GEMINI_API_KEY)");
    }
    Map<String, Object> body = new HashMap<>();
    body.put("model", model);
    body.put("response_format", responseFormat);
    body.put(
        "messages",
        List.of(
            Map.of("role", "system", "content", prompt), Map.of("role", "user", "content", input)));
    if (maxTokens != null) {
      body.put("max_tokens", maxTokens);
    }
    ResponseEntity<byte[]> response =
        TrendHttp.request(
            "Gemini",
            () -> {
              try {
                return client
                    .post()
                    .uri("/v1beta/openai/chat/completions")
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
        throw new IllegalStateException("Gemini returned an empty response (" + request + ")");
      }
      payload = json.readTree(bytes);
    } catch (JacksonException exception) {
      throw new IllegalStateException("Gemini returned invalid response JSON (" + request + ")");
    }
    if (payload.path("error").isObject()) {
      throw new IllegalStateException(
          "Gemini HTTP "
              + response.getStatusCode().value()
              + " ("
              + request
              + ", "
              + errorDetails(payload.path("error"))
              + ")");
    }
    JsonNode choice = payload.path("choices").path(0);
    String content = choice.path("message").path("content").asText("");
    int promptTokens = payload.path("usage").path("prompt_tokens").asInt(0);
    int totalTokens = payload.path("usage").path("total_tokens").asInt(promptTokens);
    var completion =
        new Completion(
            content, payload.toString(), model, promptTokens, totalTokens - promptTokens);
    JsonNode refusal = choice.path("message").path("refusal");
    if (refusal.isString()) {
      throw new UnusableCompletionException(
          completion,
          "Gemini refused to generate the completion ("
              + request
              + ", reason="
              + safe(refusal.asText())
              + ")");
    }
    String reason = choice.path("finish_reason").asText("missing");
    if (!"stop".equals(reason) || content.isBlank()) {
      throw new UnusableCompletionException(
          completion,
          "Gemini returned an incomplete completion ("
              + request
              + ", finish_reason="
              + safe(reason)
              + ", empty_content="
              + content.isBlank()
              + ", "
              + completionUsage(payload)
              + ")");
    }
    return completion;
  }

  private String completionUsage(JsonNode payload) {
    JsonNode usage = payload.path("usage");
    return "model="
        + safe(payload.path("model").asText(model))
        + ", prompt_tokens="
        + usage.path("prompt_tokens").asText("unavailable")
        + ", completion_tokens="
        + usage.path("completion_tokens").asText("unavailable")
        + ", total_tokens="
        + usage.path("total_tokens").asText("unavailable")
        + ", reasoning_tokens="
        + usage.path("completion_tokens_details").path("reasoning_tokens").asText("unavailable");
  }

  private IllegalStateException httpError(RestClientResponseException exception) {
    String status = "Gemini HTTP " + exception.getStatusCode().value();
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
        + safe(error.path("type").asText(error.path("status").asText(null)))
        + ", code="
        + safe(error.path("code").asText(null))
        + ", param="
        + safe(error.path("param").asText(null))
        + ", message="
        + safe(error.path("message").asText(null));
  }

  private String requestId(HttpHeaders headers) {
    String id = headers == null ? null : headers.getFirst("x-goog-request-id");
    if (id == null && headers != null) {
      id = headers.getFirst("x-request-id");
    }
    return "request_id=" + safe(id);
  }

  private String safe(String value) {
    return TrendHttp.logValue(value, apiKey);
  }
}
