package com.banban.ddeulgak.trendidea.adapter.in;

import com.banban.ddeulgak.trendidea.application.port.in.CollectArticles;
import com.banban.ddeulgak.trendidea.application.port.in.PrepareIdeas;
import java.time.LocalDate;
import java.time.ZoneId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@EnableScheduling
@ConditionalOnProperty(name = "idea-pipeline.enabled", havingValue = "true")
class IdeaPipelineSchedule {
  private static final Logger log = LoggerFactory.getLogger(IdeaPipelineSchedule.class);
  private static final String SEOUL = "Asia/Seoul";

  private final CollectArticles articles;
  private final PrepareIdeas ideas;
  private final int days;
  private final String initialStartDate;
  private final int initialDays;

  IdeaPipelineSchedule(
      CollectArticles articles,
      PrepareIdeas ideas,
      @Value("${idea-pipeline.days}") int days,
      @Value("${idea-pipeline.initial-start-date}") String initialStartDate,
      @Value("${idea-pipeline.initial-days}") int initialDays) {
    this.articles = articles;
    this.ideas = ideas;
    this.days = days;
    this.initialStartDate = initialStartDate;
    this.initialDays = initialDays;
  }

  @Scheduled(cron = "${idea-pipeline.article-cron}", zone = SEOUL)
  void collectArticles() {
    articles.collect();
  }

  @Scheduled(cron = "${idea-pipeline.idea-cron}", zone = SEOUL)
  void prepareIdeas() {
    prepare(LocalDate.now(ZoneId.of(SEOUL)).plusDays(1), days);
  }

  @EventListener(ApplicationReadyEvent.class)
  void prepareInitialIdeas() {
    if (initialStartDate.isBlank()) {
      return;
    }
    LocalDate startDate = LocalDate.parse(initialStartDate);
    Thread.ofVirtual()
        .name("initial-ideas")
        .start(() -> {
          articles.collect();
          prepare(startDate, initialDays);
        });
  }

  private void prepare(LocalDate startDate, int days) {
    try {
      ideas.prepare(startDate, days);
    } catch (RuntimeException exception) {
      log.error("Idea preparation failed from {} ({})", startDate, exception.getMessage());
    }
  }
}
