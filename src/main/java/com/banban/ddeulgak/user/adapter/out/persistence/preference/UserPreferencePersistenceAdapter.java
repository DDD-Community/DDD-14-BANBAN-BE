package com.banban.ddeulgak.user.adapter.out.persistence.preference;

import com.banban.ddeulgak.user.application.domain.UserPreference;
import com.banban.ddeulgak.user.application.port.out.UserPreferenceRepository;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class UserPreferencePersistenceAdapter implements UserPreferenceRepository {

  private final UserPreferenceJpaRepository userPreferenceJpaRepository;

  @Override
  public UserPreference save(UserPreference preference) {
    return toDomain(userPreferenceJpaRepository.save(toEntity(preference)));
  }

  @Override
  public Optional<UserPreference> findByUserId(UUID userId) {
    return userPreferenceJpaRepository.findById(userId).map(this::toDomain);
  }

  private UserPreferenceJpaEntity toEntity(UserPreference preference) {
    return new UserPreferenceJpaEntity(
        preference.userId(),
        preference.interestCategory(),
        preference.ideaType(),
        preference.notificationTime(),
        preference.pushEnabled(),
        null);
  }

  private UserPreference toDomain(UserPreferenceJpaEntity entity) {
    return new UserPreference(
        entity.getUserId(),
        entity.getInterestCategory(),
        entity.getIdeaType(),
        entity.getNotificationTime(),
        entity.isPushEnabled());
  }
}
