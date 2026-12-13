package com.banban.ddeulgak.common.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("cors")
public record CorsProperties(List<String> allowedOrigins) {}
