package com.banban.ddeulgak.user.adapter.out.persistence.user;

import com.banban.ddeulgak.user.application.domain.User;
import com.banban.ddeulgak.user.application.port.out.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class UserPersistenceAdapter implements UserRepository {

  private final UserJpaRepository userJpaRepository;

  @Override
  public User save(User user) {
    UserJpaEntity saved = userJpaRepository.save(new UserJpaEntity());
    return new User(saved.getId());
  }
}
