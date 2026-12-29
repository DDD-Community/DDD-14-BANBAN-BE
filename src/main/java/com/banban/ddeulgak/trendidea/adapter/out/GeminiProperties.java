package com.banban.ddeulgak.trendidea.adapter.out;

import java.math.BigDecimal;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("gemini")
record GeminiProperties(
    String baseUrl,
    String apiKey,
    String model,
    BigDecimal usdPerMillionInputTokens,
    BigDecimal usdPerMillionOutputTokens) {}
