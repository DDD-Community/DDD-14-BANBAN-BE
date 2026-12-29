package com.banban.ddeulgak.trendidea.adapter.out;

import java.math.BigDecimal;
import java.time.Duration;
import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.api.CallAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisorChain;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
class AiCallLog implements CallAdvisor {
  static final String STEP = "step";
  static final String INPUT = "input";

  private final JdbcTemplate jdbc;
  private final BigDecimal inputPrice;
  private final BigDecimal outputPrice;

  AiCallLog(
      JdbcTemplate jdbc,
      @Value("${idea-pipeline.usd-per-million-input-tokens}") BigDecimal inputPrice,
      @Value("${idea-pipeline.usd-per-million-output-tokens}") BigDecimal outputPrice) {
    this.jdbc = jdbc;
    this.inputPrice = inputPrice;
    this.outputPrice = outputPrice;
  }

  @Override
  public ChatClientResponse adviseCall(ChatClientRequest request, CallAdvisorChain chain) {
    long startedAt = System.nanoTime();
    ChatClientResponse response = chain.nextCall(request);
    long latencyMs = Duration.ofNanos(System.nanoTime() - startedAt).toMillis();
    var answer = response.chatResponse();
    Usage usage = answer.getMetadata().getUsage();
    int outputTokens = usage.getTotalTokens() - usage.getPromptTokens();
    jdbc.update(
        """
        INSERT INTO ai_calls (
            step, model, input, response, latency_ms, prompt_tokens, output_tokens, cost_usd)
        VALUES (?, ?, CAST(? AS jsonb), ?, ?, ?, ?, ?)
        """,
        request.context().get(STEP),
        answer.getMetadata().getModel(),
        request.context().get(INPUT),
        answer.getResult().getOutput().getText(),
        latencyMs,
        usage.getPromptTokens(),
        outputTokens,
        cost(usage.getPromptTokens(), outputTokens));
    return response;
  }

  private BigDecimal cost(int promptTokens, int outputTokens) {
    return inputPrice
        .multiply(BigDecimal.valueOf(promptTokens))
        .add(outputPrice.multiply(BigDecimal.valueOf(outputTokens)))
        .movePointLeft(6);
  }

  @Override
  public String getName() {
    return "aiCallLog";
  }

  @Override
  public int getOrder() {
    return 0;
  }
}
