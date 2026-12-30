package com.banban.ddeulgak.user.application.port.out;

import com.banban.ddeulgak.user.application.domain.User;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository {

  User create();

  Optional<User> findById(UUID userId);

  boolean updateNickname(UUID userId, String nickname);

  void withdraw(UUID userId, String reasons, String detail);
}
