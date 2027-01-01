package com.banban.ddeulgak.reaction.application.port.in;

import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

public interface IdeaReactions {
  Map<Type, Reaction> find(UUID userId, Idea idea);

  void add(UUID userId, Idea idea, Type type);

  void remove(UUID userId, Idea idea, Type type);

  enum Type {
    USER,
    BUILDER
  }

  record Idea(int categoryId, LocalDate date, int rank) {}

  record Reaction(long count, boolean reacted) {}
}
