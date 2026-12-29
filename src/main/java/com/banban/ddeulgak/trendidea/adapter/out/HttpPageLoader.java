package com.banban.ddeulgak.trendidea.adapter.out;

import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Objects;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
class HttpPageLoader {
  private static final String USER_AGENT = "DdeulgakBot/1.0";

  private final RestClient client;

  HttpPageLoader() {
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
            .defaultHeader(HttpHeaders.USER_AGENT, USER_AGENT)
            .build();
  }

  String load(String url) {
    byte[] page = client.get().uri(URI.create(url)).retrieve().body(byte[].class);
    return new String(Objects.requireNonNull(page, "Empty page"), StandardCharsets.UTF_8);
  }
}
