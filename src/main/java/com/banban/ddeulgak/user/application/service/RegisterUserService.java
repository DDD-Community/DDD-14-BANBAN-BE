package com.banban.ddeulgak.user.application.service;

import com.banban.ddeulgak.user.application.domain.IdeaType;
import com.banban.ddeulgak.user.application.domain.InterestCategory;
import com.banban.ddeulgak.user.application.domain.User;
import com.banban.ddeulgak.user.application.domain.UserPreference;
import com.banban.ddeulgak.user.application.port.in.RegisterUserCommand;
import com.banban.ddeulgak.user.application.port.in.RegisterUserResult;
import com.banban.ddeulgak.user.application.port.in.RegisterUserUseCase;
import com.banban.ddeulgak.user.application.port.out.UserPreferenceRepository;
import com.banban.ddeulgak.user.application.port.out.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class RegisterUserService implements RegisterUserUseCase {

  private final UserRepository userRepository;
  private final UserPreferenceRepository userPreferenceRepository;

  @Override
  @Transactional
  public RegisterUserResult register(RegisterUserCommand command) {
    User user = userRepository.save(User.create());
    userPreferenceRepository.save(
        new UserPreference(
            user.id(),
            InterestCategory.valueOf(command.interestCategory()),
            IdeaType.valueOf(command.ideaType()),
            command.notificationTime(),
            command.pushEnabled()));
    return new RegisterUserResult(user.id());
  }
}
