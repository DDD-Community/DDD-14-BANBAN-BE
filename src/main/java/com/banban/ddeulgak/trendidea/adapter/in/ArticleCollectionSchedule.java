package com.banban.ddeulgak.trendidea.adapter.in;

import com.banban.ddeulgak.trendidea.application.port.in.CollectArticles;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@EnableScheduling
@ConditionalOnProperty(name = "idea-pipeline.enabled", havingValue = "true")
class ArticleCollectionSchedule {
  private final CollectArticles articles;

  ArticleCollectionSchedule(CollectArticles articles) {
    this.articles = articles;
  }

  @Scheduled(cron = "${idea-pipeline.article-cron}", zone = "Asia/Seoul")
  void collect() {
    articles.collect();
  }
}
