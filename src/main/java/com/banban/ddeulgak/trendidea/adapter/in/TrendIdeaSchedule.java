package com.banban.ddeulgak.trendidea.adapter.in;

import com.banban.ddeulgak.trendidea.application.port.in.CollectTrendIdeas;
import java.time.LocalDate;
import java.time.ZoneId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@EnableScheduling
@ConditionalOnProperty(name = "trend-ideas.enabled", havingValue = "true")
class TrendIdeaSchedule {
  private static final String SEOUL = "Asia/Seoul";
  private static final Logger log = LoggerFactory.getLogger(TrendIdeaSchedule.class);
  private final CollectTrendIdeas collector;

  TrendIdeaSchedule(CollectTrendIdeas collector) {
    this.collector = collector;
  }

  @Scheduled(cron = "${trend-ideas.cron}", zone = SEOUL)
  void collect() {
    LocalDate date = LocalDate.now(ZoneId.of(SEOUL));
    try {
      collector.collect(date);
    } catch (RuntimeException exception) {
      log.error("Trend idea collection failed for date {} ({})", date, exception.getMessage());
    }
  }
}
