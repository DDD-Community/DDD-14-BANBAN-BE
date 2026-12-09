package com.banban.ddeulgak.common.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("jwt")
public record JwtProperties(
    String secret,
    String issuer,
    String audience,
    Duration accessTokenTtl,
    Duration refreshTokenTtl) {}
