package com.banban.ddeulgak.trendidea.application.domain;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public final class IdeaPlan {
  public static final int DAILY_COUNT = 5;

  private static final Comparator<IdeaCandidate> PRIORITY =
      Comparator.comparingInt((IdeaCandidate candidate) -> candidate.articles().size())
          .thenComparing(IdeaCandidate::latestPublishedAt)
          .reversed();

  private IdeaPlan() {}

  public static List<IdeaCandidate> select(
      List<IdeaCandidate> candidates,
      List<RecentIdeaCard> recent,
      List<List<Integer>> similarGroups,
      int limit) {
    Set<IdeaCandidate> excluded = new HashSet<>();
    for (List<Integer> group : similarGroups) {
      List<IdeaCandidate> members =
          group.stream()
              .filter(index -> index >= recent.size())
              .map(index -> candidates.get(index - recent.size()))
              .sorted(PRIORITY)
              .toList();
      boolean alreadyPublished = group.stream().anyMatch(index -> index < recent.size());
      excluded.addAll(alreadyPublished ? members : members.subList(1, members.size()));
    }

    Set<String> keywords =
        recent.stream().map(card -> normalize(card.keyword())).collect(Collectors.toSet());
    List<IdeaCandidate> selected = new ArrayList<>();
    List<IdeaCandidate> repeatedKeywords = new ArrayList<>();
    for (IdeaCandidate candidate : candidates.stream().sorted(PRIORITY).toList()) {
      if (excluded.contains(candidate)) {
        continue;
      }
      (keywords.add(normalize(candidate.draft().keyword())) ? selected : repeatedKeywords)
          .add(candidate);
    }
    int missing = Math.clamp(limit - selected.size(), 0, repeatedKeywords.size());
    selected.addAll(repeatedKeywords.subList(0, missing));
    return List.copyOf(selected);
  }

  public static List<List<IdeaCandidate>> distribute(List<IdeaCandidate> selected, int days) {
    int total = Math.min(selected.size(), days * DAILY_COUNT);
    List<IdeaCandidate> remaining = new ArrayList<>(selected);
    remaining.sort(PRIORITY);
    List<List<IdeaCandidate>> plan = new ArrayList<>();
    for (int day = 0; day < days; day++) {
      int count = total / days + (day < total % days ? 1 : 0);
      List<IdeaCandidate> picked = new ArrayList<>(onePerCategory(remaining, count));
      remaining.removeAll(picked);
      while (picked.size() < count) {
        picked.add(remaining.removeFirst());
      }
      plan.add(List.copyOf(picked));
    }
    return List.copyOf(plan);
  }

  private static List<IdeaCandidate> onePerCategory(List<IdeaCandidate> remaining, int count) {
    Map<TrendCategory, List<IdeaCandidate>> byCategory =
        remaining.stream()
            .collect(
                Collectors.groupingBy(
                    candidate -> candidate.draft().category(),
                    LinkedHashMap::new,
                    Collectors.toList()));
    return byCategory.values().stream()
        .sorted(Comparator.<List<IdeaCandidate>>comparingInt(Collection::size).reversed())
        .limit(count)
        .map(List::getFirst)
        .toList();
  }

  private static String normalize(String keyword) {
    return keyword == null ? "" : keyword.replaceAll("\\s+", "").toLowerCase(Locale.ROOT);
  }
}
