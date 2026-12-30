package com.banban.ddeulgak.notification.adapter.out.persistence.notification;

import com.banban.ddeulgak.notification.application.domain.Notification;
import com.banban.ddeulgak.notification.application.port.out.NotificationRepository;
import java.time.ZoneOffset;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class NotificationPersistenceAdapter implements NotificationRepository {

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
}
