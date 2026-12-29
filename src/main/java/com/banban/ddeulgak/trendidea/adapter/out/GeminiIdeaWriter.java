package com.banban.ddeulgak.trendidea.adapter.out;

import com.banban.ddeulgak.trendidea.application.domain.Article;
import com.banban.ddeulgak.trendidea.application.domain.ArticleSignal;
import com.banban.ddeulgak.trendidea.application.domain.IdeaDraft;
import com.banban.ddeulgak.trendidea.application.domain.IdeaDraft.LongField;
import com.banban.ddeulgak.trendidea.application.domain.RecentIdeaCard;
import com.banban.ddeulgak.trendidea.application.domain.TrendCategory;
import com.banban.ddeulgak.trendidea.application.port.out.IdeaWriter;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.regex.Pattern;
import java.util.stream.IntStream;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
class GeminiIdeaWriter implements IdeaWriter {
  private static final Pattern JOINED_SENTENCES = Pattern.compile("[.?!][^\\s.?!\\d]");
  private static final Pattern POLITE_ENDING = Pattern.compile("[요죠][.]?$");

  private final ChatClient chat;
  private final JsonMapper json;

  GeminiIdeaWriter(ChatClient.Builder chat, AiCallLog calls, JsonMapper json) {
    this.chat = chat.defaultAdvisors(calls).build();
    this.json = json;
  }

  @Override
  public List<ArticleSignal> screen(List<Article> articles) {
    var input =
        numbered(
            articles.size(),
            index -> {
              Article article = articles.get(index);
              return new ArticleInput(index + 1, article.title(), article.lead());
            });
    return ask("article-screen", Map.of("articles", input), Screening.class).picked().stream()
        .map(pick ->
            new ArticleSignal(articles.get(pick.id() - 1), pick.type(), pick.who(), pick.what()))
        .toList();
  }

  @Override
  public List<List<ArticleSignal>> group(List<ArticleSignal> signals) {
    var input =
        numbered(
            signals.size(),
            index -> {
              ArticleSignal signal = signals.get(index);
              return new SignalInput(
                  index + 1, signal.article().title(), signal.who(), signal.what());
            });
    Set<Integer> remaining = new TreeSet<>(numbered(signals.size(), index -> index + 1));
    List<List<Integer>> groups = new ArrayList<>();
    for (Group group : ask("article-group", Map.of("articles", input), Grouping.class).groups()) {
      groups.add(group.ids().stream().filter(remaining::remove).toList());
    }
    remaining.forEach(id -> groups.add(List.of(id)));
    return groups.stream()
        .filter(ids -> !ids.isEmpty())
        .map(ids -> ids.stream().map(id -> signals.get(id - 1)).toList())
        .toList();
  }

  @Override
  public Optional<IdeaDraft> write(List<Source> sources) {
    return ask(
            "idea-card",
            cardInput(sources, Source::body),
            cardInput(sources, source -> source.signal().article().url()),
            Cards.class)
        .cards()
        .stream()
        .filter(card -> !card.painSourceIds().isEmpty())
        .findFirst()
        .map(card -> card.toDraft(sources.size()));
  }

  @Override
  public IdeaDraft shorten(IdeaDraft draft) {
    List<LongField> longFields = draft.longFields();
    var answer = ask("idea-shorten", Map.of("card", draft, "fields", longFields), Shortening.class);
    Map<String, String> texts = new HashMap<>();
    for (LongField target : longFields) {
      answer.fields().stream()
          .filter(field -> field.field().equals(target.field()))
          .flatMap(field -> field.texts().stream())
          .filter(text -> fits(target, text))
          .findFirst()
          .ifPresent(text -> texts.put(target.field(), text));
    }
    return draft.replace(texts);
  }

  @Override
  public List<List<Integer>> findSimilar(List<RecentIdeaCard> cards) {
    var input =
        numbered(
            cards.size(),
            index -> {
              RecentIdeaCard card = cards.get(index);
              return new IdeaInput(
                  index + 1, card.keyword(), card.ideaName(), card.pain(), card.solution());
            });
    return ask("idea-similar", Map.of("ideas", input), Similarity.class).groups().stream()
        .map(group -> group.ids().stream().map(id -> id - 1).toList())
        .toList();
  }

  private <T> T ask(String prompt, Object input, Class<T> type) {
    return ask(prompt, input, input, type);
  }

  private <T> T ask(String prompt, Object input, Object loggedInput, Class<T> type) {
    return chat.prompt()
        .system(new ClassPathResource("prompts/" + prompt + ".txt"))
        .user(json.writeValueAsString(input))
        .advisors(advisor ->
            advisor
                .param(AiCallLog.STEP, prompt)
                .param(AiCallLog.INPUT, json.writeValueAsString(loggedInput)))
        .call()
        .entity(type, ChatClient.EntityParamSpec::useProviderStructuredOutput);
  }

  private static <T> List<T> numbered(int size, IntFunction<T> convert) {
    return IntStream.range(0, size).mapToObj(convert).toList();
  }

  private static Map<String, ?> cardInput(List<Source> sources, Function<Source, String> text) {
    return Map.of(
        "sources",
        numbered(
            sources.size(),
            index -> {
              Source source = sources.get(index);
              return new SourceInput(
                  index + 1, source.signal().article().title(), text.apply(source));
            }),
        "signal",
        sources.stream()
            .map(Source::signal)
            .map(signal -> new Signal(signal.type(), signal.who(), signal.what()))
            .toList());
  }

  private static boolean fits(LongField field, String text) {
    if (text.isBlank()
        || text.codePointCount(0, text.length()) > field.max()
        || JOINED_SENTENCES.matcher(text).find()) {
      return false;
    }
    return switch (field.field()) {
      case "hook" -> text.endsWith("?");
      case "description", "happening", "pain", "solution" -> POLITE_ENDING.matcher(text).find();
      default -> !field.field().endsWith(".reason") || POLITE_ENDING.matcher(text).find();
    };
  }

  private record ArticleInput(int id, String title, String summary) {}

  private record SignalInput(int id, String title, String who, String what) {}

  private record SourceInput(int id, String title, String text) {}

  private record Signal(String type, String who, String what) {}

  private record IdeaInput(
      int id, String keyword, String idea_name, String pain, String solution) {}

  private record Screening(List<Pick> picked) {}

  @JsonPropertyOrder
  private record Pick(int id, String type, String who, String what, String evidence) {}

  private record Grouping(List<Group> groups) {}

  @JsonPropertyOrder
  private record Group(List<Integer> ids, String issue) {}

  private record Similarity(List<SimilarGroup> groups) {}

  @JsonPropertyOrder
  private record SimilarGroup(List<Integer> ids, String reason) {}

  private record Shortening(List<ShortField> fields) {}

  @JsonPropertyOrder
  private record ShortField(String field, List<String> texts) {}

  @JsonPropertyOrder
  private record Cards(List<Card> cards, List<Excluded> excluded) {}

  @JsonPropertyOrder
  private record Excluded(String keyword, String reason) {}

  @JsonPropertyOrder
  private record Card(
      String keyword,
      String description,
      String hook,
      String idea_name,
      String happening,
      List<Integer> picks,
      String target,
      String pain,
      List<Integer> painSourceIds,
      String solution,
      List<Feature> features,
      TrendCategory category) {

    IdeaDraft toDraft(int sourceCount) {
      return new IdeaDraft(
          category,
          keyword,
          description,
          hook,
          idea_name,
          happening,
          picks.stream().filter(id -> id >= 1 && id <= sourceCount).distinct().limit(3).toList(),
          target,
          pain,
          solution,
          features.stream()
              .map(feature -> new IdeaDraft.Feature(feature.name(), feature.reason()))
              .toList());
    }
  }

  @JsonPropertyOrder
  private record Feature(String name, String reason) {}
}
