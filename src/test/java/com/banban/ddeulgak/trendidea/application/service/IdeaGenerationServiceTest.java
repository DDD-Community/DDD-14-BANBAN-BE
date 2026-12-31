package com.banban.ddeulgak.trendidea.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.banban.ddeulgak.trendidea.application.domain.Article;
import com.banban.ddeulgak.trendidea.application.domain.ArticleSignal;
import com.banban.ddeulgak.trendidea.application.domain.IdeaDraft;
import com.banban.ddeulgak.trendidea.application.domain.IdeaDraft.Feature;
import com.banban.ddeulgak.trendidea.application.domain.TrendCategory;
import com.banban.ddeulgak.trendidea.application.port.out.ArticleSource;
import com.banban.ddeulgak.trendidea.application.port.out.ArticleStore;
import com.banban.ddeulgak.trendidea.application.port.out.IdeaWriter;
import com.banban.ddeulgak.trendidea.application.port.out.IdeaWriter.Source;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class IdeaGenerationServiceTest {
  private final ArticleStore articles = mock();
  private final ArticleSource source = mock();
  private final IdeaWriter writer = mock();
  private final IdeaGenerationService service = new IdeaGenerationService(articles, source, writer);

  @BeforeEach
  void setUp() {
    when(source.body(any())).thenReturn("가".repeat(4000));
    when(writer.screen(any()))
        .thenAnswer(call ->
            call.<List<Article>>getArgument(0).stream()
                .map(article -> new ArticleSignal(article, "불편", "사람", "불편"))
                .toList());
  }

  @Test
  void writesOneCardPerGroupFromAtMostThreeBodies() {
    publish(25);
    when(writer.group(any())).thenAnswer(call -> List.of(call.<List<ArticleSignal>>getArgument(0)));
    when(writer.write(any())).thenReturn(Optional.of(draft("짧은 질문?")));

    var candidates = service.generate(Instant.EPOCH, Instant.MAX, Set.of());

    assertThat(candidates)
        .singleElement()
        .satisfies(candidate -> assertThat(candidate.articles()).hasSize(25));
    var sources = ArgumentCaptor.<List<Source>>captor();
    verify(writer).write(sources.capture());
    assertThat(sources.getValue()).hasSize(3).allMatch(value -> value.body().length() == 3000);
  }

  @Test
  void keepsShortenedCardAndDropsCardStillOverTheLimit() {
    publish(2);
    when(writer.group(any()))
        .thenAnswer(
            call -> call.<List<ArticleSignal>>getArgument(0).stream().map(List::of).toList());
    var fixable = draft("고칠 수 있는 아주아주아주 긴 질문인가요?");
    var stubborn = draft("끝까지 줄어들지 않는 아주아주 긴 질문인가요?");
    when(writer.write(any())).thenReturn(Optional.of(fixable), Optional.of(stubborn));
    when(writer.shorten(fixable)).thenReturn(draft("짧은 질문?"));
    when(writer.shorten(stubborn)).thenReturn(stubborn);

    assertThat(service.generate(Instant.EPOCH, Instant.MAX, Set.of()))
        .extracting(candidate -> candidate.draft().hook())
        .containsExactly("짧은 질문?");
  }

  @Test
  void shortensOnceMoreWhenStillOverTheLimit() {
    publish(1);
    when(writer.group(any())).thenAnswer(call -> List.of(call.<List<ArticleSignal>>getArgument(0)));
    var first = draft("한 번에 줄어들지 않는 아주아주 긴 질문인가요?");
    var second = draft("한 번 줄였지만 아직도 조금 긴 질문인가요?");
    when(writer.write(any())).thenReturn(Optional.of(first));
    when(writer.shorten(first)).thenReturn(second);
    when(writer.shorten(second)).thenReturn(draft("짧은 질문?"));

    assertThat(service.generate(Instant.EPOCH, Instant.MAX, Set.of()))
        .extracting(candidate -> candidate.draft().hook())
        .containsExactly("짧은 질문?");
  }

  @Test
  void dropsOnlyTheCardWhenShorteningFails() {
    publish(1);
    when(writer.group(any())).thenAnswer(call -> List.of(call.<List<ArticleSignal>>getArgument(0)));
    when(writer.write(any())).thenReturn(Optional.of(draft("고칠 수 있는 아주아주아주 긴 질문인가요?")));
    when(writer.shorten(any())).thenThrow(new IllegalStateException("finish_reason=length"));

    assertThat(service.generate(Instant.EPOCH, Instant.MAX, Set.of())).isEmpty();
  }

  @Test
  void stopsWhenTooManyCallsFail() {
    publish(20);
    when(writer.group(any()))
        .thenAnswer(
            call -> call.<List<ArticleSignal>>getArgument(0).stream().map(List::of).toList());
    when(writer.write(any())).thenThrow(new IllegalStateException("Gemini HTTP 429"));

    assertThatThrownBy(() -> service.generate(Instant.EPOCH, Instant.MAX, Set.of()))
        .hasMessage("Idea card failed for 20 of 20");
  }

  private void publish(int count) {
    when(articles.published(any(), any()))
        .thenReturn(
            IntStream.range(0, count)
                .mapToObj(id ->
                    new Article(
                        "https://example.com/" + id, "언론사", "제목", "앞부분", Instant.EPOCH, null))
                .toList());
  }

  private IdeaDraft draft(String hook) {
    return new IdeaDraft(
        TrendCategory.ETC,
        "키워드",
        "설명이에요.",
        hook,
        "이름",
        "현황이에요.",
        List.of(1),
        "사람",
        "불편해요.",
        "해결돼요.",
        List.of(new Feature("기능", "할 수 있어요"), new Feature("기능", "할 수 있어요")));
  }
}
