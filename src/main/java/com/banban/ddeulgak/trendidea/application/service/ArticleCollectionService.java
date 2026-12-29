package com.banban.ddeulgak.trendidea.application.service;

import com.banban.ddeulgak.trendidea.application.domain.Article;
import com.banban.ddeulgak.trendidea.application.port.in.CollectArticles;
import com.banban.ddeulgak.trendidea.application.port.out.ArticleSource;
import com.banban.ddeulgak.trendidea.application.port.out.ArticleSource.Feed;
import com.banban.ddeulgak.trendidea.application.port.out.ArticleSource.Link;
import com.banban.ddeulgak.trendidea.application.port.out.ArticleStore;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
class ArticleCollectionService implements CollectArticles {
  private static final Logger log = LoggerFactory.getLogger(ArticleCollectionService.class);

  private final ArticleSource source;
  private final ArticleStore store;

  ArticleCollectionService(ArticleSource source, ArticleStore store) {
    this.source = source;
    this.store = store;
  }

  @Override
  public void collect() {
    var feedsByPress = source.feeds().stream().collect(Collectors.groupingBy(Feed::press));
    try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
      feedsByPress.values().forEach(feeds -> executor.execute(() -> feeds.forEach(this::collect)));
    }
  }

  private void collect(Feed feed) {
    List<Link> links;
    try {
      links = source.links(feed);
    } catch (RuntimeException exception) {
      log.error("Article feed failed for {} ({})", feed.url(), exception.getMessage());
      return;
    }
    int saved = 0;
    int excluded = 0;
    int failed = 0;
    for (Link link : links) {
      if (store.exists(link.url())) {
        continue;
      }
      try {
        Article article = source.read(link);
        store.save(article);
        if (article.exclusion() == null) {
          saved++;
        } else {
          excluded++;
        }
      } catch (RuntimeException exception) {
        failed++;
        log.warn("Article read failed for {} ({})", link.url(), exception.getMessage());
      }
    }
    log.info(
        "Articles collected from {}: listed {}, saved {}, excluded {}, failed {}",
        feed.url(),
        links.size(),
        saved,
        excluded,
        failed);
  }
}
