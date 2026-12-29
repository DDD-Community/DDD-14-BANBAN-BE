package com.banban.ddeulgak.trendidea.adapter.out;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.banban.ddeulgak.trendidea.application.domain.Article;
import com.banban.ddeulgak.trendidea.application.domain.ArticleSignal;
import com.banban.ddeulgak.trendidea.application.domain.TrendCategory;
import com.banban.ddeulgak.trendidea.application.port.out.IdeaWriter.Source;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.metadata.ChatResponseMetadata;
import org.springframework.ai.chat.metadata.DefaultUsage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.jdbc.core.JdbcTemplate;
import tools.jackson.databind.json.JsonMapper;

class GeminiIdeaWriterTest {
  private static final String CARD =
      """
      {"cards":[{"keyword":"키워드","description":"설명","hook":"질문","idea_name":"이름",
      "happening":"현황","picks":[1,2],"target":"사람","pain":"불편","painSourceIds":[1],
      "solution":"해결","features":[{"name":"가","reason":"나"},{"name":"다","reason":"라"}],
      "category":"FOOD"}],"excluded":[]}
      """;

  private final ChatModel model = mock();
  private final JdbcTemplate jdbc = mock();
  private GeminiIdeaWriter writer;

  @BeforeEach
  void setUp() {
    when(model.getOptions()).thenReturn(OpenAiChatOptions.builder().build());
    var calls = new AiCallLog(jdbc, new BigDecimal("0.3"), new BigDecimal("2.5"));
    writer = new GeminiIdeaWriter(ChatClient.builder(model), calls, JsonMapper.builder().build());
  }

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
  void requestsCardInPromptOrderAndLogsUrlInsteadOfBody() {
    answer(CARD);

    var draft = writer.write(List.of(new Source(signal(1), "기사 본문"))).orElseThrow();

    assertThat(draft.category()).isEqualTo(TrendCategory.FOOD);
    assertThat(draft.picks()).containsExactly(1);
    var prompt = ArgumentCaptor.<Prompt>captor();
    verify(model).call(prompt.capture());
    assertThat(prompt.getValue().getUserMessage().getText()).contains("기사 본문");
    var options = (OpenAiChatOptions) prompt.getValue().getOptions();
    assertThat(options.getOutputSchema())
        .containsSubsequence(
            "\"keyword\"",
            "\"happening\"",
            "\"pain\"",
            "\"solution\"",
            "\"features\"",
            "\"category\"");
    var logged = ArgumentCaptor.forClass(Object[].class);
    verify(jdbc).update(contains("ai_calls"), logged.capture());
    assertThat(Arrays.toString(logged.getValue()))
        .contains("idea-card", "https://example.com/1", "0.0008")
        .doesNotContain("기사 본문");
  }

  @Test
  void replacesLongFieldWithTheFirstCompleteTextWithinTheLimit() {
    answer(CARD.replace("질문", "이번 달 이자는 얼마나 더 내야 할까?"));
    var draft = writer.write(List.of(new Source(signal(1), "기사 본문"))).orElseThrow();
    answer(
        """
        {"fields":[{"field":"hook","texts":["이번 달 이자는 얼마나 더 내야 하나?",
        "이자는 얼마?짧게 고침?","이자가 얼마나 늘까","이자는 얼마나 늘까?","얼마?"]},
        {"field":"pain","texts":["요청하지 않은 칸이에요."]}]}
        """);

    assertThat(writer.shorten(draft)).isEqualTo(draft.replace(Map.of("hook", "이자는 얼마나 늘까?")));
  }

  private void answer(String content) {
    var metadata = ChatResponseMetadata.builder().usage(new DefaultUsage(1000, 200)).build();
    when(model.call(any(Prompt.class)))
        .thenReturn(
            new ChatResponse(List.of(new Generation(new AssistantMessage(content))), metadata));
  }

  private ArticleSignal signal(int id) {
    var article =
        new Article("https://example.com/" + id, "언론사", "제목 " + id, "앞부분", Instant.EPOCH, null);
    return new ArticleSignal(article, "불편", "사람", "불편");
  }
}
