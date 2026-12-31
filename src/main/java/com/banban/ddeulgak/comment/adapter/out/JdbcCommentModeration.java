package com.banban.ddeulgak.comment.adapter.out;

import com.banban.ddeulgak.comment.application.port.in.CommentModeration;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
@RequiredArgsConstructor
class JdbcCommentModeration implements CommentModeration {
  private final JdbcClient jdbc;

  @Override
  public List<ReportedComment> reported(UUID moderatorId, int offset, int limit) {
    requireModerator(moderatorId);
    if (offset < 0 || limit < 1 || limit > 100) {
      throw new IllegalArgumentException("Provide a nonnegative offset and a limit of 1 to 100");
    }
    return jdbc.sql(
            """
            SELECT c.id, c.parent_id, c.author_id, c.body,
                   CASE WHEN c.deleted_at IS NOT NULL THEN 'DELETED'
                        WHEN c.hidden_at IS NOT NULL THEN 'HIDDEN_BY_REPORT'
                        ELSE 'VISIBLE' END AS status,
                   count(*) AS report_count,
                   count(*) FILTER (WHERE r.report_round = c.report_round) AS active_report_count,
                   max(r.created_at) AS last_reported_at
            FROM card_comments c
            JOIN card_comment_reports r ON r.comment_id = c.id
            GROUP BY c.id
            ORDER BY last_reported_at DESC, c.id DESC
            LIMIT :limit OFFSET :offset
            """)
        .param("limit", limit)
        .param("offset", offset)
        .query(ReportedComment.class)
        .list();
  }

  @Override
  public List<ReportDetail> reports(UUID moderatorId, UUID commentId) {
    requireModerator(moderatorId);
    return jdbc.sql(
            """
            SELECT r.reason, r.created_at, r.report_round = c.report_round AS active
            FROM card_comment_reports r JOIN card_comments c ON c.id = r.comment_id
            WHERE r.comment_id = :id
            ORDER BY r.report_round DESC, r.created_at DESC, r.reporter_id
            """)
        .param("id", commentId)
        .query(ReportDetail.class)
        .list();
  }

  @Override
  public void updateVisibility(UUID moderatorId, UUID commentId, boolean hidden) {
    requireModerator(moderatorId);
    int updated =
        jdbc.sql(
                """
                UPDATE card_comments
                SET hidden_at = CASE WHEN :hidden THEN coalesce(hidden_at, CURRENT_TIMESTAMP) ELSE NULL END,
                    report_round = CASE WHEN NOT :hidden AND hidden_at IS NOT NULL
                                        THEN report_round + 1 ELSE report_round END
                WHERE id = :id AND deleted_at IS NULL
                """)
            .param("hidden", hidden)
            .param("id", commentId)
            .update();
    if (updated == 0) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Comment not found");
    }
  }

  private void requireModerator(UUID moderatorId) {
    boolean admin =
        jdbc.sql(
                """
                SELECT EXISTS (
                    SELECT 1 FROM users u
                    WHERE u.id = :id AND u.role = 'ADMIN'
                      AND NOT EXISTS (SELECT 1 FROM user_withdrawals w WHERE w.user_id = u.id)
                )
                """)
            .param("id", moderatorId)
            .query(Boolean.class)
            .single();
    if (!admin) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Moderator access required");
    }
  }
}
