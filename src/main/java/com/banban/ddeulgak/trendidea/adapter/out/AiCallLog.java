package com.banban.ddeulgak.trendidea.adapter.out;

import com.banban.ddeulgak.trendidea.adapter.out.TrendGeminiClient.Completion;
import java.math.BigDecimal;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
class AiCallLog {
  private final JdbcTemplate jdbc;
  private final GeminiProperties gemini;

  AiCallLog(JdbcTemplate jdbc, GeminiProperties gemini) {
    this.jdbc = jdbc;
    this.gemini = gemini;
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
    return gemini
        .usdPerMillionInputTokens()
        .multiply(BigDecimal.valueOf(completion.promptTokens()))
        .add(
            gemini
                .usdPerMillionOutputTokens()
                .multiply(BigDecimal.valueOf(completion.outputTokens())))
        .movePointLeft(6);
  }
}
