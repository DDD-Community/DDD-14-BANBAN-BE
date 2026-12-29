package com.banban.ddeulgak.trendidea.adapter.out;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.banban.ddeulgak.trendidea.adapter.out.TrendGeminiClient.Completion;
import com.banban.ddeulgak.trendidea.adapter.out.TrendGeminiClient.UnusableCompletionException;
import com.banban.ddeulgak.trendidea.application.domain.Article;
import com.banban.ddeulgak.trendidea.application.domain.ArticleSignal;
import com.banban.ddeulgak.trendidea.application.domain.TrendCategory;
import com.banban.ddeulgak.trendidea.application.port.out.IdeaWriter.Source;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class GeminiIdeaWriterTest {
  private static final String CARD =
      """
      {"cards":[{"keyword":"키워드","description":"설명","hook":"질문","idea_name":"이름",
      "happening":"현황","picks":[1],"target":"사람","pain":"불편","painSourceIds":[%d],
      "solution":"해결","features":[{"name":"가","reason":"나"},{"name":"다","reason":"라"}],
      "category":"FOOD"}],"excluded":[]}
      """;

  private final TrendGeminiClient gemini = mock();
  private final AiCallLog calls = mock();
  private final GeminiIdeaWriter writer =
      new GeminiIdeaWriter(gemini, calls, JsonMapper.builder().build(), Duration.ZERO);

  @Test
  void keepsEverySignalExactlyOnceWhenGroupingAnswerIsIncomplete() {
    answer("{\"groups\":[{\"ids\":[1,3],\"issue\":\"\"},{\"ids\":[3,9],\"issue\":\"\"}]}");
    var first = signal(1);
    var second = signal(2);
    var third = signal(3);

    assertThat(writer.group(List.of(first, second, third)))
        .containsExactly(List.of(first, third), List.of(second));
  }

  @Test
  void retriesInvalidCardAndLogsUrlInsteadOfBody() {
    answer(CARD.formatted(2), CARD.formatted(1));

    var draft = writer.write(List.of(new Source(signal(1), "기사 본문")));

    assertThat(draft.orElseThrow().category()).isEqualTo(TrendCategory.FOOD);
    var input = ArgumentCaptor.<String>captor();
    verify(calls)
        .save(eq("CARD"), any(), any(), contains("painSourceIds has an unknown id"), anyLong());
    verify(calls).save(eq("CARD"), input.capture(), any(), eq(null), anyLong());
    assertThat(input.getValue()).contains("https://example.com/1").doesNotContain("기사 본문");
  }

  @Test
  void offersEveryCategory() {
    answer(CARD.formatted(1));

    writer.write(List.of(new Source(signal(1), "기사 본문")));

    var format = ArgumentCaptor.<Map<String, ?>>captor();
    verify(gemini).exchange(any(), any(), format.capture(), any());
    var categories =
        JsonMapper.builder().build().valueToTree(format.getValue()).findValue("category");
    assertThat(categories.path("enum").valueStream().map(JsonNode::asString))
        .containsExactly(
            Arrays.stream(TrendCategory.values()).map(Enum::name).toArray(String[]::new));
  }

  @Test
  void recordsResponseAndCostOfTruncatedAnswer() {
    var truncated = completion("잘린 답");
    when(gemini.exchange(any(), any(), any(), any()))
        .thenThrow(new UnusableCompletionException(truncated, "finish_reason=length"))
        .thenReturn(completion(CARD.formatted(1)));

    writer.write(List.of(new Source(signal(1), "기사 본문")));

    verify(calls).save(eq("CARD"), any(), eq(truncated), eq("finish_reason=length"), anyLong());
  }

  @Test
  void failsAfterTwoInvalidAnswers() {
    answer(CARD.formatted(2));

    assertThatThrownBy(() -> writer.write(List.of(new Source(signal(1), "기사 본문"))))
        .hasMessage("Invalid AI answer: painSourceIds has an unknown id");
  }

  @Test
  void replacesLongFieldWithTheFirstCompleteTextWithinTheLimit() {
    answer(CARD.formatted(1).replace("질문", "이번 달 이자는 얼마나 더 내야 할까?"));
    var draft = writer.write(List.of(new Source(signal(1), "기사 본문"))).orElseThrow();
    answer(
        """
        {"fields":[{"field":"hook","texts":["이번 달 이자는 얼마나 더 내야 하나?",
        "이자는 얼마?짧게 고침?","이자가 얼마나 늘까","이자는 얼마나 늘까?","얼마?"]},
        {"field":"pain","texts":["요청하지 않은 칸이에요."]}]}
        """);

    assertThat(writer.shorten(draft)).isEqualTo(draft.replace(Map.of("hook", "이자는 얼마나 늘까?")));
  }

  private void answer(String first, String... others) {
    var stub = when(gemini.exchange(any(), any(), any(), any())).thenReturn(completion(first));
    for (String other : others) {
      stub = stub.thenReturn(completion(other));
    }
  }

  private Completion completion(String content) {
    return new Completion(content, content, "model", 1, 1);
  }

  private ArticleSignal signal(int id) {
    var article =
        new Article("https://example.com/" + id, "언론사", "제목 " + id, "앞부분", Instant.EPOCH, null);
    return new ArticleSignal(article, "불편", "사람", "불편");
  }
}
