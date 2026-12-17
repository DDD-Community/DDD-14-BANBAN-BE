package com.banban.ddeulgak.trendidea.adapter.out;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.function.Supplier;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.databind.JsonNode;

final class TrendHttp {
  private TrendHttp() {}

  static RestClient client(String baseUrl, Duration readTimeout) {
    var http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    var factory = new JdkClientHttpRequestFactory(http);
    factory.setReadTimeout(readTimeout);
    return RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
  }

  static <T> T request(String provider, Supplier<T> call) {
    long startedAt = System.nanoTime();
    try {
      T response = call.get();
      if (response == null) {
        throw new IllegalStateException(provider + " returned an empty response");
      }
      return response;
    } catch (RestClientResponseException exception) {
      throw new IllegalStateException(provider + " HTTP " + exception.getStatusCode().value());
    } catch (RestClientException exception) {
      throw new IllegalStateException(
          provider
              + " request failed after "
              + Duration.ofNanos(System.nanoTime() - startedAt).toMillis()
              + " ms ("
              + exception.getClass().getSimpleName()
              + ", root cause "
              + exception.getMostSpecificCause().getClass().getName()
              + ")");
    }
  }

  static String logValue(String value, String... credentials) {
    if (value == null || value.isBlank()) {
      return "unavailable";
    }
    for (String credential : credentials) {
      if (!credential.isEmpty()) {
        value = value.replace(credential, "[redacted]");
      }
    }
    value = value.replaceAll("[\\p{Cntrl}]+", " ").strip();
    return value.length() <= 500 ? value : value.substring(0, 500) + "…";
  }

  static JsonNode array(JsonNode response, String field, String provider) {
    JsonNode array = response.path(field);
    if (!array.isArray()) {
      throw new IllegalStateException(provider + " response is missing " + field);
    }
    return array;
  }
}
