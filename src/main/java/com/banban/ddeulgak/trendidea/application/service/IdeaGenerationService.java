package com.banban.ddeulgak.trendidea.application.service;

import com.banban.ddeulgak.trendidea.application.domain.Article;
import com.banban.ddeulgak.trendidea.application.domain.ArticleSignal;
import com.banban.ddeulgak.trendidea.application.domain.IdeaCandidate;
import com.banban.ddeulgak.trendidea.application.domain.IdeaDraft;
import com.banban.ddeulgak.trendidea.application.port.out.ArticleSource;
import com.banban.ddeulgak.trendidea.application.port.out.ArticleStore;
import com.banban.ddeulgak.trendidea.application.port.out.IdeaWriter;
import com.banban.ddeulgak.trendidea.application.port.out.IdeaWriter.Source;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Function;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
class IdeaGenerationService {
  private static final Logger log = LoggerFactory.getLogger(IdeaGenerationService.class);
  private static final int SCREEN_SIZE = 20;
  private static final int MAX_SOURCES = 3;
  private static final int MAX_BODY_LENGTH = 3000;
  private static final int CONCURRENCY = 10;
  private static final int MAX_FAILURE_PERCENT = 10;

  private final ArticleStore articles;
  private final ArticleSource source;
  private final IdeaWriter writer;

  IdeaGenerationService(ArticleStore articles, ArticleSource source, IdeaWriter writer) {
    this.articles = articles;
    this.source = source;
    this.writer = writer;
  }

  List<IdeaCandidate> generate(Instant from, Instant to, Set<String> usedUrls) {
    List<Article> published =
        articles.published(from, to).stream()
            .filter(article -> !usedUrls.contains(article.url()))
            .toList();
    List<ArticleSignal> signals =
        runAll("screen", batches(published), writer::screen).stream()
            .flatMap(Collection::stream)
            .toList();
    List<List<ArticleSignal>> groups = signals.isEmpty() ? List.of() : writer.group(signals);
    List<IdeaCandidate> candidates =
        runAll("card", groups, this::candidate).stream().flatMap(Optional::stream).toList();
    log.info(
        "Ideas generated: articles {}, signals {}, groups {}, cards {}",
        published.size(),
        signals.size(),
        groups.size(),
        candidates.size());
    return candidates;
  }

  private Optional<IdeaCandidate> candidate(List<ArticleSignal> group) {
    List<Source> sources = new ArrayList<>();
    for (ArticleSignal signal : group.subList(0, Math.min(group.size(), MAX_SOURCES))) {
      String body = source.body(signal.article());
      sources.add(new Source(signal, body.substring(0, Math.min(body.length(), MAX_BODY_LENGTH))));
    }
    return writer
        .write(sources)
        .flatMap(this::fitLength)
        .map(
            draft -> new IdeaCandidate(draft, group.stream().map(ArticleSignal::article).toList()));
  }

  private Optional<IdeaDraft> fitLength(IdeaDraft draft) {
    if (draft.longFields().isEmpty()) {
      return Optional.of(draft);
    }
    IdeaDraft shortened;
    try {
      shortened = writer.shorten(draft);
    } catch (RuntimeException exception) {
      log.warn("Idea dropped: {} ({})", draft.ideaName(), exception.getMessage());
      return Optional.empty();
    }
    if (shortened.longFields().isEmpty()) {
      return Optional.of(shortened);
    }
    log.warn("Idea dropped for length: {} {}", draft.ideaName(), shortened.longFields());
    return Optional.empty();
  }

  private static List<List<Article>> batches(List<Article> articles) {
    List<List<Article>> batches = new ArrayList<>();
    for (int start = 0; start < articles.size(); start += SCREEN_SIZE) {
      batches.add(articles.subList(start, Math.min(start + SCREEN_SIZE, articles.size())));
    }
    return batches;
  }

  private <T, R> List<R> runAll(String step, List<T> inputs, Function<T, R> task) {
    List<R> results = new ArrayList<>();
    int failures = 0;
    try (var executor = Executors.newFixedThreadPool(CONCURRENCY)) {
      List<Future<R>> futures =
          inputs.stream().map(input -> executor.submit(() -> task.apply(input))).toList();
      for (Future<R> future : futures) {
        try {
          results.add(future.get());
        } catch (ExecutionException exception) {
          failures++;
          log.warn("Idea {} failed ({})", step, exception.getCause().getMessage());
        } catch (InterruptedException exception) {
          executor.shutdownNow();
          Thread.currentThread().interrupt();
          throw new IllegalStateException("Idea " + step + " interrupted", exception);
        }
      }
    }
    if (failures * 100 > inputs.size() * MAX_FAILURE_PERCENT) {
      throw new IllegalStateException(
          "Idea " + step + " failed for " + failures + " of " + inputs.size());
    }
    return results;
  }
}
