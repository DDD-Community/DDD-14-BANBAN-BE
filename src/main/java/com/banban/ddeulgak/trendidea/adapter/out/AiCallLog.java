package com.banban.ddeulgak.trendidea.adapter.out;

import com.banban.ddeulgak.trendidea.adapter.out.TrendGeminiClient.Completion;
import java.math.BigDecimal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
class AiCallLog {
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

  void save(String step, String input, Completion completion, String error, long latencyMs) {
    jdbc.update(
        """
        INSERT INTO ai_calls (
            step, model, input, response, error, latency_ms, prompt_tokens, output_tokens, cost_usd)
        VALUES (?, ?, CAST(? AS jsonb), ?, ?, ?, ?, ?, ?)
        """,
        step,
        completion == null ? null : completion.model(),
        input,
        completion == null ? null : completion.response(),
        error,
        latencyMs,
        completion == null ? null : completion.promptTokens(),
        completion == null ? null : completion.outputTokens(),
        completion == null ? null : cost(completion));
  }

  private BigDecimal cost(Completion completion) {
    return inputPrice
        .multiply(BigDecimal.valueOf(completion.promptTokens()))
        .add(outputPrice.multiply(BigDecimal.valueOf(completion.outputTokens())))
        .movePointLeft(6);
  }
}
