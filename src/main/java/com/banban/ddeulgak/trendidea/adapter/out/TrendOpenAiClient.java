package com.banban.ddeulgak.trendidea.adapter.out;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

@Component
class TrendOpenAiClient {
  private final RestClient client;
  private final String apiKey;
  private final String model;

  TrendOpenAiClient(
      @Value("${trend-ideas.openai-base-url}") String baseUrl,
      @Value("${trend-ideas.openai-key}") String apiKey,
      @Value("${trend-ideas.openai-model}") String model) {
    this.client = TrendHttp.client(baseUrl, Duration.ofSeconds(120));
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
    JsonNode response =
        TrendHttp.request(
            "OpenAI",
            () ->
                client
                    .post()
                    .uri("/v1/chat/completions")
                    .headers(headers -> headers.setBearerAuth(apiKey))
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(JsonNode.class));
    JsonNode choice = response.path("choices").path(0);
    String content = choice.path("message").path("content").asText("");
    if (choice.path("message").path("refusal").isString()) {
      throw new IllegalStateException("OpenAI refused to generate the completion");
    }
    String reason = choice.path("finish_reason").asText("missing");
    if (!"stop".equals(reason) || content.isBlank()) {
      throw new IllegalStateException(
          "OpenAI returned an incomplete completion (finish_reason="
              + reason
              + ", empty_content="
              + content.isBlank()
              + ")");
    }
    return content;
  }
}
