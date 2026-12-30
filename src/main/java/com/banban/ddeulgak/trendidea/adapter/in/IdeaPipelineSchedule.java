package com.banban.ddeulgak.trendidea.adapter.in;

import com.banban.ddeulgak.trendidea.application.port.in.CollectArticles;
import com.banban.ddeulgak.trendidea.application.port.in.PrepareIdeas;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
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
  private final AtomicBoolean preparing = new AtomicBoolean();

  IdeaPipelineSchedule(CollectArticles articles, PrepareIdeas ideas) {
    this.articles = articles;
    this.ideas = ideas;
  }

  @Scheduled(cron = "${idea-pipeline.article-cron}", zone = SEOUL)
  void collectArticles() {
    articles.collect();
  }

  @Scheduled(cron = "${idea-pipeline.idea-cron}", zone = SEOUL)
  void prepareIdeas() {
    if (preparing.compareAndSet(false, true)) {
      runPreparation();
    }
  }

  boolean triggerIdeas() {
    if (!preparing.compareAndSet(false, true)) {
      return false;
    }
    Thread.startVirtualThread(this::runPreparation);
    return true;
  }

  private void runPreparation() {
    try {
      prepareIdeas(LocalDate.now(ZoneId.of(SEOUL)));
    } finally {
      preparing.set(false);
    }
  }

  void prepareIdeas(LocalDate today) {
    LocalDate startDate = today.plusDays(1);
    LocalDate endDate = startDate.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY));
    int days = Math.toIntExact(ChronoUnit.DAYS.between(startDate, endDate)) + 1;
    try {
      ideas.prepare(startDate, days);
    } catch (RuntimeException exception) {
      log.error("Idea preparation failed from {} ({})", startDate, exception.getMessage());
    }
  }
}
