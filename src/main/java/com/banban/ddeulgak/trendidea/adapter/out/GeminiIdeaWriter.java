package com.banban.ddeulgak.trendidea.adapter.out;

import com.banban.ddeulgak.trendidea.adapter.out.TrendGeminiClient.Completion;
import com.banban.ddeulgak.trendidea.adapter.out.TrendGeminiClient.UnusableCompletionException;
import com.banban.ddeulgak.trendidea.application.domain.Article;
import com.banban.ddeulgak.trendidea.application.domain.ArticleSignal;
import com.banban.ddeulgak.trendidea.application.domain.IdeaDraft;
import com.banban.ddeulgak.trendidea.application.domain.IdeaDraft.LongField;
import com.banban.ddeulgak.trendidea.application.domain.RecentIdeaCard;
import com.banban.ddeulgak.trendidea.application.domain.TrendCategory;
import com.banban.ddeulgak.trendidea.application.port.out.IdeaWriter;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.IntStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
class GeminiIdeaWriter implements IdeaWriter {
  private static final Logger log = LoggerFactory.getLogger(GeminiIdeaWriter.class);
  private static final int MAX_ATTEMPTS = 2;
  private static final int SHORTEN_MAX_TOKENS = 2000;
  private static final Pattern JOINED_SENTENCES = Pattern.compile("[.?!][^\\s.?!\\d]");
  private static final Pattern POLITE_ENDING = Pattern.compile("[요죠][.]?$");
  private static final Map<String, ?> TEXT = Map.of("type", "string");
  private static final Map<String, ?> NUMBER = Map.of("type", "integer");

  private final TrendGeminiClient gemini;
  private final AiCallLog calls;
  private final JsonMapper json;
  private final Duration retryDelay;
  private final String screenPrompt = prompt("article-screen");
  private final String groupPrompt = prompt("article-group");
  private final String cardPrompt = prompt("idea-card");
  private final String similarPrompt = prompt("idea-similar");
  private final String shortenPrompt = prompt("idea-shorten");

  GeminiIdeaWriter(
      TrendGeminiClient gemini,
      AiCallLog calls,
      JsonMapper json,
      @Value("${idea-pipeline.retry-delay}") Duration retryDelay) {
    this.gemini = gemini;
    this.calls = calls;
    this.json = json;
    this.retryDelay = retryDelay;
  }

  @Override
  public List<ArticleSignal> screen(List<Article> articles) {
    var input =
        Map.of(
            "articles",
            numbered(
                articles,
                (id, article) ->
                    Map.of("id", id, "title", article.title(), "summary", article.lead())));
    return call(
        "SCREEN",
        screenPrompt,
        input,
        input,
        schema(
            "picked",
            object(
                "picked",
                array(
                    object(
                        "id",
                        NUMBER,
                        "type",
                        options(List.of("불편", "요청", "숨은 니즈")),
                        "who",
                        TEXT,
                        "what",
                        TEXT,
                        "evidence",
                        TEXT)))),
        null,
        Picked.class,
        picked -> {
          List<Integer> ids = picked.picked().stream().map(Pick::id).toList();
          requireIds("picked", ids, articles.size());
          require(Set.copyOf(ids).size() == ids.size(), "picked has duplicate ids");
          return picked.picked().stream()
              .map(pick ->
                  new ArticleSignal(
                      articles.get(pick.id() - 1), pick.type(), pick.who(), pick.what()))
              .toList();
        });
  }

  @Override
  public List<List<ArticleSignal>> group(List<ArticleSignal> signals) {
    var input =
        Map.of(
            "articles",
            numbered(
                signals,
                (id, signal) ->
                    Map.of(
                        "id",
                        id,
                        "title",
                        signal.article().title(),
                        "who",
                        signal.who(),
                        "what",
                        signal.what())));
    return call(
        "GROUP",
        groupPrompt,
        input,
        input,
        schema("groups", object("groups", array(object("ids", array(NUMBER), "issue", TEXT)))),
        null,
        Groups.class,
        groups -> {
          Set<Integer> remaining =
              new TreeSet<>(IntStream.rangeClosed(1, signals.size()).boxed().toList());
          List<List<ArticleSignal>> grouped = new ArrayList<>();
          for (Group group : groups.groups()) {
            List<ArticleSignal> members =
                group.ids().stream()
                    .filter(remaining::remove)
                    .map(id -> signals.get(id - 1))
                    .toList();
            if (!members.isEmpty()) {
              grouped.add(members);
            }
          }
          if (!remaining.isEmpty()) {
            log.warn("Grouping missed {} of {} articles", remaining.size(), signals.size());
            remaining.forEach(id -> grouped.add(List.of(signals.get(id - 1))));
          }
          return List.copyOf(grouped);
        });
  }

  @Override
  public Optional<IdeaDraft> write(List<Source> sources) {
    return call(
        "CARD",
        cardPrompt,
        cardInput(sources, Source::body),
        cardInput(sources, source -> source.signal().article().url()),
        schema(
            "cards",
            object(
                "cards",
                array(
                    object(
                        "keyword",
                        TEXT,
                        "description",
                        TEXT,
                        "hook",
                        TEXT,
                        "idea_name",
                        TEXT,
                        "happening",
                        TEXT,
                        "picks",
                        array(NUMBER),
                        "target",
                        TEXT,
                        "pain",
                        TEXT,
                        "painSourceIds",
                        array(NUMBER),
                        "solution",
                        TEXT,
                        "features",
                        array(object("name", TEXT, "reason", TEXT)),
                        "category",
                        options(Arrays.stream(TrendCategory.values()).map(Enum::name).toList()))),
                "excluded",
                array(object("keyword", TEXT, "reason", TEXT)))),
        null,
        Cards.class,
        cards -> {
          require(cards.cards().size() <= 1, "more than one card");
          return cards.cards().stream().findFirst().map(card -> draft(card, sources.size()));
        });
  }

  @Override
  public IdeaDraft shorten(IdeaDraft draft) {
    List<LongField> longFields = draft.longFields();
    var input = Map.of("card", draft, "fields", longFields);
    return call(
        "SHORTEN",
        shortenPrompt,
        input,
        input,
        schema("fields", object("fields", array(object("field", TEXT, "texts", array(TEXT))))),
        SHORTEN_MAX_TOKENS,
        ShortFields.class,
        fields -> {
          Map<String, String> texts = new HashMap<>();
          for (LongField target : longFields) {
            fields.fields().stream()
                .filter(field -> field.field().equals(target.field()))
                .flatMap(field -> field.texts().stream())
                .map(String::strip)
                .filter(text -> fits(target, text))
                .findFirst()
                .ifPresent(text -> texts.put(target.field(), text));
          }
          return draft.replace(texts);
        });
  }

  @Override
  public List<List<Integer>> findSimilar(List<RecentIdeaCard> cards) {
    if (cards.size() < 2) {
      return List.of();
    }
    var input =
        Map.of(
            "ideas",
            numbered(
                cards,
                (id, card) -> {
                  Map<String, Object> idea = new LinkedHashMap<>();
                  idea.put("id", id);
                  idea.put("keyword", card.keyword());
                  idea.put("idea_name", card.ideaName());
                  idea.put("pain", card.pain());
                  idea.put("solution", card.solution());
                  return idea;
                }));
    return call(
        "SIMILAR",
        similarPrompt,
        input,
        input,
        schema("groups", object("groups", array(object("ids", array(NUMBER), "reason", TEXT)))),
        null,
        SimilarGroups.class,
        groups -> {
          List<Integer> ids =
              groups.groups().stream().flatMap(group -> group.ids().stream()).toList();
          requireIds("groups", ids, cards.size());
          require(Set.copyOf(ids).size() == ids.size(), "groups has duplicate ids");
          return groups.groups().stream()
              .map(group -> group.ids().stream().map(id -> id - 1).toList())
              .filter(group -> group.size() > 1)
              .toList();
        });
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

  private static Map<String, ?> cardInput(List<Source> sources, Function<Source, String> text) {
    Map<String, Object> numbered = new LinkedHashMap<>();
    for (int index = 0; index < sources.size(); index++) {
      Source source = sources.get(index);
      numbered.put(
          String.valueOf(index + 1),
          Map.of(
              "type",
              "news",
              "title",
              source.signal().article().title(),
              "text",
              text.apply(source)));
    }
    return Map.of(
        "sources",
        numbered,
        "signal",
        sources.stream()
            .map(Source::signal)
            .map(
                signal -> Map.of("type", signal.type(), "who", signal.who(), "what", signal.what()))
            .toList());
  }

  private static IdeaDraft draft(Card card, int sourceCount) {
    requireIds("picks", card.picks(), sourceCount);
    requireIds("painSourceIds", card.painSourceIds(), sourceCount);
    require(!card.painSourceIds().isEmpty(), "painSourceIds is empty");
    require(card.features().size() >= 2 && card.features().size() <= 3, "features is not 2..3");
    List<String> texts =
        List.of(
            card.keyword(),
            card.description(),
            card.hook(),
            card.idea_name(),
            card.happening(),
            card.target(),
            card.pain(),
            card.solution());
    require(texts.stream().noneMatch(String::isBlank), "card has a blank field");
    require(
        card.features().stream()
            .noneMatch(feature -> feature.name().isBlank() || feature.reason().isBlank()),
        "feature has a blank field");
    return new IdeaDraft(
        card.category(),
        card.keyword().strip(),
        card.description().strip(),
        card.hook().strip(),
        card.idea_name().strip(),
        card.happening().strip(),
        card.picks().stream().distinct().limit(3).toList(),
        card.target().strip(),
        card.pain().strip(),
        card.painSourceIds().stream().distinct().toList(),
        card.solution().strip(),
        card.features());
  }

  private <T, R> R call(
      String step,
      String prompt,
      Map<String, ?> input,
      Map<String, ?> loggedInput,
      Map<String, ?> format,
      Integer maxTokens,
      Class<T> type,
      Function<T, R> convert) {
    for (int attempt = 1; ; attempt++) {
      long startedAt = System.nanoTime();
      Completion completion = null;
      try {
        completion = gemini.exchange(prompt, json.writeValueAsString(input), format, maxTokens);
        R result = convert.apply(json.readValue(completion.content(), type));
        save(step, loggedInput, completion, null, startedAt);
        return result;
      } catch (RuntimeException exception) {
        if (exception instanceof UnusableCompletionException unusable) {
          completion = unusable.completion();
        }
        save(step, loggedInput, completion, exception.getMessage(), startedAt);
        if (attempt == MAX_ATTEMPTS) {
          throw exception;
        }
      }
      pause();
    }
  }

  private void save(
      String step, Map<String, ?> input, Completion completion, String error, long startedAt) {
    long latencyMs = Duration.ofNanos(System.nanoTime() - startedAt).toMillis();
    calls.save(step, json.writeValueAsString(input), completion, error, latencyMs);
  }

  private void pause() {
    try {
      Thread.sleep(retryDelay);
    } catch (InterruptedException exception) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException("AI call interrupted", exception);
    }
  }

  private static <T> List<Map<String, ?>> numbered(
      List<T> items, BiFunction<Integer, T, Map<String, ?>> convert) {
    List<Map<String, ?>> numbered = new ArrayList<>();
    for (int index = 0; index < items.size(); index++) {
      numbered.add(convert.apply(index + 1, items.get(index)));
    }
    return numbered;
  }

  private static void requireIds(String field, List<Integer> ids, int max) {
    require(ids.stream().allMatch(id -> id >= 1 && id <= max), field + " has an unknown id");
  }

  private static void require(boolean valid, String message) {
    if (!valid) {
      throw new IllegalStateException("Invalid AI answer: " + message);
    }
  }

  private static String prompt(String name) {
    try {
      return new ClassPathResource("prompts/" + name + ".txt")
          .getContentAsString(StandardCharsets.UTF_8);
    } catch (IOException exception) {
      throw new UncheckedIOException(exception);
    }
  }

  private static Map<String, ?> schema(String name, Map<String, ?> schema) {
    return Map.of(
        "type",
        "json_schema",
        "json_schema",
        Map.of("name", name, "strict", true, "schema", schema));
  }

  private static Map<String, ?> object(Object... fields) {
    Map<String, Object> properties = new LinkedHashMap<>();
    for (int index = 0; index < fields.length; index += 2) {
      properties.put((String) fields[index], fields[index + 1]);
    }
    return Map.of(
        "type",
        "object",
        "properties",
        properties,
        "required",
        List.copyOf(properties.keySet()),
        "additionalProperties",
        false);
  }

  private static Map<String, ?> array(Map<String, ?> items) {
    return Map.of("type", "array", "items", items);
  }

  private static Map<String, ?> options(List<String> values) {
    return Map.of("type", "string", "enum", values);
  }

  private record Picked(List<Pick> picked) {}

  private record Pick(int id, String type, String who, String what, String evidence) {}

  private record Groups(List<Group> groups) {}

  private record Group(List<Integer> ids, String issue) {}

  private record SimilarGroups(List<SimilarGroup> groups) {}

  private record SimilarGroup(List<Integer> ids, String reason) {}

  private record Cards(List<Card> cards, List<Excluded> excluded) {}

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
      List<IdeaDraft.Feature> features,
      TrendCategory category) {}

  private record Excluded(String keyword, String reason) {}

  private record ShortFields(List<ShortField> fields) {}

  private record ShortField(String field, List<String> texts) {}
}
