package com.banban.ddeulgak.trendidea.adapter.out;

import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
class HttpPageLoader implements PageLoader {
  private final RestClient client;

  HttpPageLoader(@Value("${idea-pipeline.user-agent}") String userAgent) {
    var http =
        HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();
    var factory = new JdkClientHttpRequestFactory(http);
    factory.setReadTimeout(Duration.ofSeconds(25));
    this.client =
        RestClient.builder()
            .requestFactory(factory)
            .defaultHeader(HttpHeaders.USER_AGENT, userAgent)
            .build();
  }

  @Override
  public String load(String url) {
    byte[] page =
        TrendHttp.request(
            "Article page", () -> client.get().uri(URI.create(url)).retrieve().body(byte[].class));
    return new String(page, StandardCharsets.UTF_8);
  }
}
