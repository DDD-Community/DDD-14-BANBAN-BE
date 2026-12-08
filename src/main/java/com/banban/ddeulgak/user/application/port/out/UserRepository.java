package com.banban.ddeulgak.user.application.port.out;

import com.banban.ddeulgak.user.application.domain.User;

public interface UserRepository {

  User save(User user);
}
