package com.banban.ddeulgak.trendidea.adapter.in;

import io.swagger.v3.oas.annotations.Hidden;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@Hidden
@RestController
@ConditionalOnProperty(name = "idea-pipeline.enabled", havingValue = "true")
class IdeaTriggerController {
  private final IdeaPipelineSchedule schedule;
  private final String triggerKey;

  IdeaTriggerController(
      IdeaPipelineSchedule schedule, @Value("${idea-pipeline.trigger-key}") String triggerKey) {
    this.schedule = schedule;
    this.triggerKey = triggerKey;
  }

  @PostMapping("/internal/ideas")
  @ResponseStatus(HttpStatus.ACCEPTED)
  void trigger(@RequestHeader(name = "X-API-Key", defaultValue = "") String key) {
    if (triggerKey.isBlank() || !matches(key)) {
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
    }
    if (!schedule.triggerIdeas()) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Idea preparation is already running");
    }
  }

  private boolean matches(String key) {
    return MessageDigest.isEqual(
        triggerKey.getBytes(StandardCharsets.UTF_8), key.getBytes(StandardCharsets.UTF_8));
  }
}
