package com.banban.ddeulgak.user.adapter.out.persistence.preference;

import com.banban.ddeulgak.user.application.domain.UserPreference;
import com.banban.ddeulgak.user.application.port.out.UserPreferenceRepository;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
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

  @Override
  public void deleteByUserId(UUID userId) {
    userPreferenceJpaRepository.deleteById(userId);
  }

  @Override
  public List<UUID> findPushEnabledUserIdsByNotificationTime(
      LocalDate date, LocalTime notificationTime) {
    return userPreferenceJpaRepository.findPushEnabledUserIdsByNotificationTime(
        date, notificationTime);
  }

  private UserPreferenceJpaEntity toEntity(UserPreference preference) {
    return new UserPreferenceJpaEntity(
        preference.userId(),
        preference.notificationTime(),
        preference.pushEnabled(),
        preference.replyPushEnabled(),
        preference.previousNotificationTime(),
        preference.notificationTimeChangedOn(),
        null);
  }

  private UserPreference toDomain(UserPreferenceJpaEntity entity) {
    return new UserPreference(
        entity.getUserId(),
        entity.getNotificationTime(),
        entity.isPushEnabled(),
        entity.isReplyPushEnabled(),
        entity.getPreviousNotificationTime(),
        entity.getNotificationTimeChangedOn());
  }
}
