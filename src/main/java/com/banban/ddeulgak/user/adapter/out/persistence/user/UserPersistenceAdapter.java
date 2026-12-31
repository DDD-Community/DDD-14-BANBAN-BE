package com.banban.ddeulgak.user.adapter.out.persistence.user;

import com.banban.ddeulgak.common.domain.exception.BusinessException;
import com.banban.ddeulgak.user.application.domain.User;
import com.banban.ddeulgak.user.application.port.in.UserErrorCode;
import com.banban.ddeulgak.user.application.port.out.UserRepository;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.hibernate.id.uuid.UuidVersion7Strategy;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class UserPersistenceAdapter implements UserRepository {

  private final UserJpaRepository userJpaRepository;
  private final JdbcClient jdbc;

  @Override
  public User create() {
    UUID id = UuidVersion7Strategy.INSTANCE.generateUuid(null);
    for (int attempt = 0; attempt < 10; attempt++) {
      String nickname = "유저" + UUID.randomUUID().toString().substring(0, 8);
      int inserted =
          jdbc.sql(
                  """
                  INSERT INTO users (id, nickname, created_at, updated_at)
                  VALUES (:id, :nickname, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
                  ON CONFLICT ON CONSTRAINT users_nickname_key DO NOTHING
                  """)
              .param("id", id)
              .param("nickname", nickname)
              .update();
      if (inserted == 1) {
        return new User(id, nickname);
      }
    }
    throw new IllegalStateException("Could not allocate a unique nickname");
  }

  @Override
  public Optional<User> findById(UUID userId) {
    return userJpaRepository
        .findById(userId)
        .map(user -> new User(user.getId(), user.getNickname()));
  }

  @Override
  public boolean updateNickname(UUID userId, String nickname) {
    try {
      return jdbc.sql(
                  """
                  UPDATE users SET nickname = :nickname, updated_at = CURRENT_TIMESTAMP
                  WHERE id = :id
                  """)
              .param("id", userId)
              .param("nickname", nickname)
              .update()
          == 1;
    } catch (DuplicateKeyException exception) {
      throw new BusinessException(
          UserErrorCode.NICKNAME_ALREADY_EXISTS, "Nickname already exists", exception);
    }
  }

  @Override
  public void withdraw(UUID userId, String reasons, String detail) {
    jdbc.sql("UPDATE users SET nickname = NULL, updated_at = CURRENT_TIMESTAMP WHERE id = :id")
        .param("id", userId)
        .update();
    jdbc.sql(
            """
            INSERT INTO user_withdrawals (user_id, reasons, detail, created_at)
            VALUES (:id, :reasons, :detail, CURRENT_TIMESTAMP)
            """)
        .param("id", userId)
        .param("reasons", reasons)
        .param("detail", detail)
        .update();
  }
}
