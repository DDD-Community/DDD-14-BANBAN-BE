package com.banban.ddeulgak;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

@IntegrationTest
class CorsTest {

  static final String PATH = "/api/v1/users/me/preferences";

  @Autowired MockMvc mockMvc;

  @ParameterizedTest
  @ValueSource(strings = {"GET", "POST", "PUT", "PATCH", "DELETE"})
  void preflightFromAllowedOriginSucceedsWithoutToken(String method) throws Exception {
    mockMvc
        .perform(
            options(PATH)
                .header("Origin", "capacitor://localhost")
                .header("Access-Control-Request-Method", method)
                .header("Access-Control-Request-Headers", "authorization,content-type"))
        .andExpect(status().isOk())
        .andExpect(header().string("Access-Control-Allow-Origin", "capacitor://localhost"));
  }

  @Test
  void preflightFromUnknownOriginIsForbidden() throws Exception {
    mockMvc
        .perform(
            options(PATH)
                .header("Origin", "https://evil.example.com")
                .header("Access-Control-Request-Method", "GET"))
        .andExpect(status().isForbidden());
  }
}
