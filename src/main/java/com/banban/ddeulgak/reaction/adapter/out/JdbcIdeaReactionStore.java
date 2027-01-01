package com.banban.ddeulgak.reaction.adapter.out;

import com.banban.ddeulgak.reaction.application.port.in.IdeaReactions.Idea;
import com.banban.ddeulgak.reaction.application.port.in.IdeaReactions.Reaction;
import com.banban.ddeulgak.reaction.application.port.in.IdeaReactions.Type;
import com.banban.ddeulgak.reaction.application.port.out.IdeaReactionStore;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class JdbcIdeaReactionStore implements IdeaReactionStore {
  private static final String WHERE_IDEA =
      """
      WHERE category_id = :category AND run_date = :date AND rank = :rank
        AND idea_type = :ideaType AND type = :type
      """;

  private final JdbcClient jdbc;

  @Override
  public Reaction find(UUID userId, Idea idea, String ideaType, Type type) {
    return statement(
            """
            SELECT count(*) AS count, count(*) FILTER (WHERE user_id = :user) > 0 AS reacted
            FROM idea_reactions
            """
                + WHERE_IDEA,
            userId,
            idea,
            ideaType,
            type)
        .query(Reaction.class)
        .single();
  }

  @Override
  public void add(UUID userId, Idea idea, String ideaType, Type type) {
    statement(
            """
            INSERT INTO idea_reactions (category_id, run_date, rank, idea_type, type, user_id)
            VALUES (:category, :date, :rank, :ideaType, :type, :user)
            ON CONFLICT DO NOTHING
            """,
            userId,
            idea,
            ideaType,
            type)
        .update();
  }

  @Override
  public void remove(UUID userId, Idea idea, String ideaType, Type type) {
    statement(
            "DELETE FROM idea_reactions " + WHERE_IDEA + " AND user_id = :user",
            userId,
            idea,
            ideaType,
            type)
        .update();
  }

  @Override
  public void removeAll(UUID userId) {
    jdbc.sql("DELETE FROM idea_reactions WHERE user_id = :user").param("user", userId).update();
  }

  private JdbcClient.StatementSpec statement(
      String sql, UUID userId, Idea idea, String ideaType, Type type) {
    return jdbc.sql(sql)
        .param("category", idea.categoryId())
        .param("date", idea.date())
        .param("rank", idea.rank())
        .param("ideaType", ideaType)
        .param("type", type.name())
        .param("user", userId);
  }
}
