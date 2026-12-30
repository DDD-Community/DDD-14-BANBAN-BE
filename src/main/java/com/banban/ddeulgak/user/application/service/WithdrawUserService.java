package com.banban.ddeulgak.user.application.service;

import com.banban.ddeulgak.user.application.port.in.UserWithdrawn;
import com.banban.ddeulgak.user.application.port.in.WithdrawUserCommand;
import com.banban.ddeulgak.user.application.port.in.WithdrawUserUseCase;
import com.banban.ddeulgak.user.application.port.out.UserPreferenceRepository;
import com.banban.ddeulgak.user.application.port.out.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class WithdrawUserService implements WithdrawUserUseCase {

  private final UserRepository userRepository;
  private final UserPreferenceRepository userPreferenceRepository;
  private final ApplicationEventPublisher eventPublisher;

  @Override
  @Transactional
  public void withdraw(WithdrawUserCommand command) {
    userPreferenceRepository.deleteByUserId(command.userId());
    userRepository.withdraw(
        command.userId(), String.join(",", command.reasons()), command.detail());
    eventPublisher.publishEvent(new UserWithdrawn(command.userId()));
  }
}
