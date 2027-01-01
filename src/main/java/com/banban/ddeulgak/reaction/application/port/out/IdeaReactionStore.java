package com.banban.ddeulgak.reaction.application.port.out;

import com.banban.ddeulgak.reaction.application.port.in.IdeaReactions.Idea;
import com.banban.ddeulgak.reaction.application.port.in.IdeaReactions.Reaction;
import com.banban.ddeulgak.reaction.application.port.in.IdeaReactions.Type;
import java.util.UUID;

public interface IdeaReactionStore {
  Reaction find(UUID userId, Idea idea, String ideaType, Type type);

  void add(UUID userId, Idea idea, String ideaType, Type type);

  void remove(UUID userId, Idea idea, String ideaType, Type type);

  void removeAll(UUID userId);
}
