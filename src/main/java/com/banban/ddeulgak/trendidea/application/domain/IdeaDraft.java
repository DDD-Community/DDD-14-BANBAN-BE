package com.banban.ddeulgak.trendidea.application.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public record IdeaDraft(
    TrendCategory category,
    String keyword,
    String description,
    String hook,
    String ideaName,
    String happening,
    List<Integer> picks,
    String target,
    String pain,
    List<Integer> painSourceIds,
    String solution,
    List<Feature> features) {

  public record Feature(String name, String reason) {}

  public record LongField(String field, String text, int max) {}

  public List<LongField> longFields() {
    List<LongField> fields = new ArrayList<>();
    fields.add(new LongField("description", description, 30));
    fields.add(new LongField("hook", hook, 18));
    fields.add(new LongField("idea_name", ideaName, 14));
    fields.add(new LongField("happening", happening, 80));
    fields.add(new LongField("target", target, 24));
    fields.add(new LongField("pain", pain, 80));
    fields.add(new LongField("solution", solution, 34));
    for (int index = 0; index < features.size(); index++) {
      fields.add(new LongField(featureField(index, "name"), features.get(index).name(), 12));
      fields.add(new LongField(featureField(index, "reason"), features.get(index).reason(), 34));
    }
    return fields.stream()
        .filter(field -> field.text().codePointCount(0, field.text().length()) > field.max())
        .toList();
  }

  public IdeaDraft replace(Map<String, String> texts) {
    List<Feature> replaced = new ArrayList<>();
    for (int index = 0; index < features.size(); index++) {
      Feature feature = features.get(index);
      replaced.add(
          new Feature(
              texts.getOrDefault(featureField(index, "name"), feature.name()),
              texts.getOrDefault(featureField(index, "reason"), feature.reason())));
    }
    return new IdeaDraft(
        category,
        keyword,
        texts.getOrDefault("description", description),
        texts.getOrDefault("hook", hook),
        texts.getOrDefault("idea_name", ideaName),
        texts.getOrDefault("happening", happening),
        picks,
        texts.getOrDefault("target", target),
        texts.getOrDefault("pain", pain),
        painSourceIds,
        texts.getOrDefault("solution", solution),
        List.copyOf(replaced));
  }

  private static String featureField(int index, String name) {
    return "features[" + index + "]." + name;
  }
}
