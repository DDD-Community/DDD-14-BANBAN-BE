package com.banban.ddeulgak.comment.adapter.out;

import com.banban.ddeulgak.comment.application.port.in.CardDiscussion;
import com.banban.ddeulgak.notification.application.port.in.NotifyReplyCommand;
import com.banban.ddeulgak.notification.application.port.in.NotifyReplyUseCase;
import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas;
import com.banban.ddeulgak.user.application.port.in.UserWithdrawn;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
class JdbcCardDiscussion implements CardDiscussion {
  private static final String VISIBLE =
      """
      NOT EXISTS (
          SELECT 1 FROM user_blocks b
          WHERE (b.blocker_id = :viewer AND b.blocked_id IN (c.author_id, p.author_id))
             OR (b.blocked_id = :viewer AND b.blocker_id IN (c.author_id, p.author_id))
      )
      """;

  private static final String SELECT_COMMENT =
      """
      SELECT c.id, c.parent_id, c.created_at, c.updated_at, c.deleted_at IS NOT NULL AS deleted,
             CASE WHEN c.deleted_at IS NOT NULL THEN 'DELETED'
                  WHEN c.hidden_at IS NOT NULL THEN 'HIDDEN_BY_REPORT'
                  ELSE 'VISIBLE' END AS status,
             c.category_id, c.run_date AS date, c.rank, c.idea_type,
             CASE WHEN c.deleted_at IS NULL AND c.hidden_at IS NULL THEN c.author_id END AS author_id,
             CASE WHEN c.deleted_at IS NULL AND c.hidden_at IS NULL THEN u.nickname END AS nickname,
             CASE WHEN c.deleted_at IS NULL AND c.hidden_at IS NULL THEN c.body END AS body,
             (SELECT count(*) FROM card_comment_hearts h
              WHERE h.comment_id = c.id AND c.deleted_at IS NULL AND c.hidden_at IS NULL) AS heart_count,
             EXISTS (SELECT 1 FROM card_comment_hearts h
                     WHERE h.comment_id = c.id AND h.user_id = :viewer
                       AND c.deleted_at IS NULL AND c.hidden_at IS NULL) AS hearted
      FROM card_comments c
      JOIN users u ON u.id = c.author_id
      LEFT JOIN card_comments p ON p.id = c.parent_id
      WHERE
      """;

  private final JdbcClient jdbc;
  private final TrendIdeas trends;
  private final NotifyReplyUseCase replyNotifications;

  @Override
  public List<AuthoredComment> listMine(UUID viewer) {
    return jdbc.sql(
            SELECT_COMMENT
                + """
                c.author_id = :viewer AND c.deleted_at IS NULL
                ORDER BY c.created_at DESC, c.id DESC
                """)
        .param("viewer", viewer)
        .query(AuthoredComment.class)
        .list();
  }

  @Override
  public List<Comment> list(UUID viewer, int categoryId, LocalDate date, int rank) {
    var card = card(categoryId, date, rank);
    return jdbc.sql(
            SELECT_COMMENT
                + VISIBLE
                + """
                AND c.category_id = :category AND c.run_date = :date
                AND c.rank = :rank AND c.idea_type = :type
                AND (c.deleted_at IS NULL OR (c.parent_id IS NULL AND EXISTS (
                    SELECT 1 FROM card_comments r
                    WHERE r.parent_id = c.id AND r.deleted_at IS NULL
                      AND NOT EXISTS (
                        SELECT 1 FROM user_blocks b
                        WHERE (b.blocker_id = :viewer AND b.blocked_id = r.author_id)
                           OR (b.blocked_id = :viewer AND b.blocker_id = r.author_id)
                      )
                )))
                ORDER BY c.created_at, c.id
                """)
        .param("viewer", viewer)
        .param("category", categoryId)
        .param("date", date)
        .param("rank", rank)
        .param("type", card.ideaType())
        .query(Comment.class)
        .list();
  }

  @Transactional
  @Override
  public Comment post(
      UUID viewer, int categoryId, LocalDate date, int rank, UUID parentId, String body) {
    body = text(body, 1000, "Comment");
    var card = card(categoryId, date, rank);
    UUID id = UUID.randomUUID();
    int inserted =
        jdbc.sql(
                """
                INSERT INTO card_comments (id, category_id, run_date, rank, idea_type, author_id, parent_id, body)
                SELECT :id, :category, :date, :rank, :type, :viewer, :parent, :body
                WHERE CAST(:parent AS uuid) IS NULL OR EXISTS (
                    SELECT 1 FROM card_comments c
                    LEFT JOIN card_comments p ON p.id = c.parent_id
                    WHERE c.id = :parent AND c.parent_id IS NULL AND c.deleted_at IS NULL
                      AND c.hidden_at IS NULL AND c.category_id = :category AND c.run_date = :date
                      AND c.rank = :rank AND c.idea_type = :type AND
                """
                    + VISIBLE
                    + " FOR SHARE OF c)")
            .param("id", id)
            .param("viewer", viewer)
            .param("category", categoryId)
            .param("date", date)
            .param("rank", rank)
            .param("type", card.ideaType())
            .param("parent", parentId)
            .param("body", body)
            .update();
    if (inserted == 0) {
      throw notFound("Reply parent");
    }
    if (parentId != null) {
      UUID parentAuthor =
          jdbc.sql("SELECT author_id FROM card_comments WHERE id = :parent")
              .param("parent", parentId)
              .query(UUID.class)
              .single();
      replyNotifications.notify(
          new NotifyReplyCommand(parentAuthor, viewer, date, categoryId, rank, id, body));
    }
    return comment(viewer, id);
  }

  @Transactional
  @Override
  public Comment edit(UUID viewer, UUID id, String body) {
    int updated =
        jdbc.sql(
                """
                UPDATE card_comments SET body = :body, updated_at = CURRENT_TIMESTAMP
                WHERE id = :id AND author_id = :viewer AND deleted_at IS NULL
                """)
            .param("body", text(body, 1000, "Comment"))
            .param("id", id)
            .param("viewer", viewer)
            .update();
    if (updated == 0) {
      throw notFound("Comment");
    }
    return comment(viewer, id);
  }

  @EventListener
  void on(UserWithdrawn event) {
    jdbc.sql(
            "UPDATE card_comments SET deleted_at = CURRENT_TIMESTAMP WHERE author_id = :user AND deleted_at IS NULL")
        .param("user", event.userId())
        .update();
    jdbc.sql("DELETE FROM card_comment_hearts WHERE user_id = :user")
        .param("user", event.userId())
        .update();
    jdbc.sql("DELETE FROM user_blocks WHERE blocker_id = :user OR blocked_id = :user")
        .param("user", event.userId())
        .update();
  }

  @Override
  public void delete(UUID viewer, UUID id) {
    if (deleteMine(viewer, List.of(id)) == 0) {
      throw notFound("Comment");
    }
  }

  @Override
  public int deleteMine(UUID viewer, List<UUID> ids) {
    if (ids.isEmpty() || ids.size() > 100) {
      throw new IllegalArgumentException("Provide 1 to 100 comment IDs");
    }
    return jdbc.sql(
            """
            UPDATE card_comments SET deleted_at = CURRENT_TIMESTAMP, updated_at = CURRENT_TIMESTAMP
            WHERE id IN (:ids) AND author_id = :viewer AND deleted_at IS NULL
            """)
        .param("ids", ids)
        .param("viewer", viewer)
        .update();
  }

  @Transactional
  @Override
  public void heart(UUID viewer, UUID id) {
    requireActive(viewer, id, "FOR SHARE OF c");
    jdbc.sql(
            """
            INSERT INTO card_comment_hearts (comment_id, user_id) VALUES (:id, :viewer)
            ON CONFLICT DO NOTHING
            """)
        .param("id", id)
        .param("viewer", viewer)
        .update();
  }

  @Override
  public void removeHeart(UUID viewer, UUID id) {
    jdbc.sql("DELETE FROM card_comment_hearts WHERE comment_id = :id AND user_id = :viewer")
        .param("id", id)
        .param("viewer", viewer)
        .update();
  }

  @Transactional
  @Override
  public void report(UUID viewer, UUID id, String reason) {
    UUID author = requireActive(viewer, id, "FOR UPDATE OF c");
    if (viewer.equals(author)) {
      throw new IllegalArgumentException("Cannot report your own comment");
    }
    int inserted =
        jdbc.sql(
                """
                INSERT INTO card_comment_reports (comment_id, reporter_id, reason, report_round)
                SELECT id, :viewer, :reason, report_round FROM card_comments WHERE id = :id
                ON CONFLICT DO NOTHING
                """)
            .param("id", id)
            .param("viewer", viewer)
            .param("reason", text(reason, 500, "Report reason"))
            .update();
    if (inserted == 1) {
      jdbc.sql(
              """
              UPDATE card_comments c SET hidden_at = CURRENT_TIMESTAMP
              WHERE c.id = :id AND c.hidden_at IS NULL AND (
                  SELECT count(*) FROM card_comment_reports r
                  WHERE r.comment_id = c.id AND r.report_round = c.report_round
              ) >= 3
              """)
          .param("id", id)
          .update();
    }
  }

  @Override
  public List<BlockedUser> blocks(UUID viewer) {
    return jdbc.sql(
            """
            SELECT u.id AS user_id, u.nickname
            FROM user_blocks b JOIN users u ON u.id = b.blocked_id
            WHERE b.blocker_id = :viewer ORDER BY b.created_at, u.id
            """)
        .param("viewer", viewer)
        .query(BlockedUser.class)
        .list();
  }

  @Override
  public void block(UUID viewer, UUID target) {
    if (viewer.equals(target)) {
      throw new IllegalArgumentException("Cannot block yourself");
    }
    if (jdbc.sql("SELECT id FROM users WHERE id = :target")
        .param("target", target)
        .query(UUID.class)
        .optional()
        .isEmpty()) {
      throw notFound("User");
    }
    jdbc.sql(
            """
            INSERT INTO user_blocks (blocker_id, blocked_id) VALUES (:viewer, :target)
            ON CONFLICT DO NOTHING
            """)
        .param("viewer", viewer)
        .param("target", target)
        .update();
  }

  @Override
  public void unblock(UUID viewer, UUID target) {
    jdbc.sql("DELETE FROM user_blocks WHERE blocker_id = :viewer AND blocked_id = :target")
        .param("viewer", viewer)
        .param("target", target)
        .update();
  }

  private TrendIdeas.Response card(int categoryId, LocalDate date, int rank) {
    return trends
        .find(categoryId, date)
        .filter(snapshot -> snapshot.cards().stream().anyMatch(card -> card.rank() == rank))
        .orElseThrow(() -> notFound("Card"));
  }

  private Comment comment(UUID viewer, UUID id) {
    return jdbc.sql(SELECT_COMMENT + VISIBLE + " AND c.id = :id")
        .param("viewer", viewer)
        .param("id", id)
        .query(Comment.class)
        .optional()
        .orElseThrow(() -> notFound("Comment"));
  }

  private UUID requireActive(UUID viewer, UUID id, String lock) {
    return jdbc.sql(
            """
            SELECT c.author_id FROM card_comments c
            LEFT JOIN card_comments p ON p.id = c.parent_id
            WHERE c.id = :id AND c.deleted_at IS NULL AND c.hidden_at IS NULL AND
            """
                + VISIBLE
                + lock)
        .param("viewer", viewer)
        .param("id", id)
        .query(UUID.class)
        .optional()
        .orElseThrow(() -> notFound("Comment"));
  }

  private static String text(String value, int limit, String field) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(field + " is required");
    }
    String stripped = value.strip();
    if (stripped.codePointCount(0, stripped.length()) > limit || stripped.indexOf(0) >= 0) {
      throw new IllegalArgumentException(field + " must be at most " + limit + " characters");
    }
    return stripped;
  }

  private static ResponseStatusException notFound(String resource) {
    return new ResponseStatusException(HttpStatus.NOT_FOUND, resource + " not found");
  }
}
