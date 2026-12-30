package com.banban.ddeulgak.notification.adapter.out.persistence.notification;

import com.banban.ddeulgak.notification.application.domain.Notification;
import com.banban.ddeulgak.notification.application.domain.NotificationType;
import com.banban.ddeulgak.notification.application.port.out.NotificationRepository;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class NotificationPersistenceAdapter implements NotificationRepository {

  private static final int RECENT_LIMIT = 50;

  private final JdbcClient jdbcClient;

  @Override
  public boolean save(Notification notification) {
    return jdbcClient
            .sql(
                """
                insert into notifications
                    (id, user_id, type, body, idea_date, category_id, rank, comment_id, created_at)
                values
                    (:id, :userId, :type, :body, :ideaDate, :categoryId, :rank, :commentId,
                     :createdAt)
                on conflict do nothing
                """)
            .param("id", notification.id())
            .param("userId", notification.userId())
            .param("type", notification.type().name())
            .param("body", notification.body())
            .param("ideaDate", notification.ideaDate())
            .param("categoryId", notification.categoryId())
            .param("rank", notification.rank())
            .param("commentId", notification.commentId())
            .param("createdAt", notification.createdAt().atOffset(ZoneOffset.UTC))
            .update()
        == 1;
  }

  @Override
  public List<Notification> findRecentByUserId(UUID userId) {
    return jdbcClient
        .sql(
            """
            select * from notifications
            where user_id = :userId
            order by created_at desc
            limit :limit
            """)
        .param("userId", userId)
        .param("limit", RECENT_LIMIT)
        .query(NotificationPersistenceAdapter::toDomain)
        .list();
  }

  @Override
  public long countUnreadByUserId(UUID userId) {
    return jdbcClient
        .sql("select count(*) from notifications where user_id = :userId and read_at is null")
        .param("userId", userId)
        .query(Long.class)
        .single();
  }

  @Override
  public void markRead(UUID userId, UUID id) {
    jdbcClient
        .sql(
            """
            update notifications set read_at = now()
            where id = :id and user_id = :userId and read_at is null
            """)
        .param("id", id)
        .param("userId", userId)
        .update();
  }

  @Override
  public void deleteByUserId(UUID userId) {
    jdbcClient
        .sql("delete from notifications where user_id = :userId")
        .param("userId", userId)
        .update();
  }

  private static Notification toDomain(ResultSet row, int rowNumber) throws SQLException {
    OffsetDateTime readAt = row.getObject("read_at", OffsetDateTime.class);
    return new Notification(
        row.getObject("id", UUID.class),
        row.getObject("user_id", UUID.class),
        NotificationType.valueOf(row.getString("type")),
        row.getString("body"),
        row.getObject("idea_date", LocalDate.class),
        row.getObject("category_id", Integer.class),
        row.getObject("rank", Integer.class),
        row.getObject("comment_id", UUID.class),
        readAt == null ? null : readAt.toInstant(),
        row.getObject("created_at", OffsetDateTime.class).toInstant());
  }
}
