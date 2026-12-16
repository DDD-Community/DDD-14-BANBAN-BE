package com.banban.ddeulgak.trendidea.adapter.out;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.http.HttpTimeoutException;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.ResourceAccessException;

class TrendHttpTest {
  @Test
  void reportsTimeoutTypeWithoutIncludingTheRequestUrl() {
    assertThatThrownBy(() ->
            TrendHttp.request(
                "SerpApi",
                () -> {
                  throw new ResourceAccessException(
                      "Request failed for https://example.com/?api_key=secret",
                      new HttpTimeoutException("request timed out"));
                }))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("SerpApi request failed after")
        .hasMessageContaining("java.net.http.HttpTimeoutException")
        .hasMessageNotContaining("api_key");
  }
}
