package com.banban.ddeulgak.user.application.service;

import com.banban.ddeulgak.common.domain.exception.BusinessException;
import com.banban.ddeulgak.user.application.domain.IdeaType;
import com.banban.ddeulgak.user.application.domain.InterestCategory;
import com.banban.ddeulgak.user.application.domain.UserPreference;
import com.banban.ddeulgak.user.application.port.in.GetUserPreferenceUseCase;
import com.banban.ddeulgak.user.application.port.in.UpdateUserPreferenceCommand;
import com.banban.ddeulgak.user.application.port.in.UpdateUserPreferenceUseCase;
import com.banban.ddeulgak.user.application.port.in.UserErrorCode;
import com.banban.ddeulgak.user.application.port.in.UserPreferenceResult;
import com.banban.ddeulgak.user.application.port.out.UserPreferenceRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class UserPreferenceService implements GetUserPreferenceUseCase, UpdateUserPreferenceUseCase {

  private final UserPreferenceRepository userPreferenceRepository;

  @Override
  @Transactional(readOnly = true)
  public UserPreferenceResult get(UUID userId) {
    return toResult(find(userId));
  }

  @Override
  @Transactional
  public UserPreferenceResult update(UpdateUserPreferenceCommand command) {
    UserPreference changed =
        find(command.userId())
            .change(
                command.interestCategory() != null
                    ? InterestCategory.valueOf(command.interestCategory())
                    : null,
                command.ideaType() != null ? IdeaType.valueOf(command.ideaType()) : null,
                command.notificationTime(),
                command.pushEnabled());
    return toResult(userPreferenceRepository.save(changed));
  }

  private UserPreference find(UUID userId) {
    return userPreferenceRepository
        .findByUserId(userId)
        .orElseThrow(
            () -> new BusinessException(UserErrorCode.USER_NOT_FOUND, "User not found: " + userId));
  }

  private static UserPreferenceResult toResult(UserPreference preference) {
    return new UserPreferenceResult(
        preference.interestCategory().name(),
        preference.ideaType().name(),
        preference.notificationTime(),
        preference.pushEnabled());
  }
}
