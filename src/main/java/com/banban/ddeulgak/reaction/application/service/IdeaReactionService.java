package com.banban.ddeulgak.reaction.application.service;

import com.banban.ddeulgak.common.domain.exception.BusinessException;
import com.banban.ddeulgak.reaction.application.port.in.IdeaReactions;
import com.banban.ddeulgak.reaction.application.port.in.ReactionErrorCode;
import com.banban.ddeulgak.reaction.application.port.out.IdeaReactionStore;
import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas;
import com.banban.ddeulgak.user.application.port.in.UserWithdrawn;
import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
class IdeaReactionService implements IdeaReactions {
  private final TrendIdeas trends;
  private final IdeaReactionStore store;

  @Override
  public Map<Type, Reaction> find(UUID userId, Idea idea) {
    String ideaType = ideaType(idea);
    Map<Type, Reaction> reactions = new EnumMap<>(Type.class);
    for (Type type : Type.values()) {
      reactions.put(type, store.find(userId, idea, ideaType, type));
    }
    return reactions;
  }

  @Override
  public void add(UUID userId, Idea idea, Type type) {
    store.add(userId, idea, ideaType(idea), type);
  }

  @Override
  public void remove(UUID userId, Idea idea, Type type) {
    store.remove(userId, idea, ideaType(idea), type);
  }

  @EventListener
  void on(UserWithdrawn event) {
    store.removeAll(event.userId());
  }

  private String ideaType(Idea idea) {
    return trends
        .find(idea.categoryId(), idea.date())
        .filter(snapshot -> snapshot.cards().stream().anyMatch(card -> card.rank() == idea.rank()))
        .map(TrendIdeas.Response::ideaType)
        .orElseThrow(() ->
            new BusinessException(ReactionErrorCode.IDEA_NOT_FOUND, "Idea not found: " + idea));
  }
}
