package com.banban.ddeulgak.notification.adapter.out.persistence.sentnotification;

import com.banban.ddeulgak.notification.application.port.out.SentNotificationRepository;
import java.time.LocalDate;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class SentNotificationPersistenceAdapter implements SentNotificationRepository {

  private final JdbcTemplate jdbcTemplate;

  @Override
  public boolean claim(UUID userId, LocalDate ideaDate) {
    return jdbcTemplate.update(
            """
            insert into sent_notifications (user_id, idea_date, sent_at)
            values (?, ?, now())
            on conflict do nothing
            """,
            userId,
            ideaDate)
        == 1;
  }
}
