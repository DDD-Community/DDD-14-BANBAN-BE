package com.banban.ddeulgak.user.application.port.out;

import com.banban.ddeulgak.user.application.domain.UserPreference;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserPreferenceRepository {

  UserPreference save(UserPreference preference);

  Optional<UserPreference> findByUserId(UUID userId);

  void deleteByUserId(UUID userId);

  List<UUID> findPushEnabledUserIdsByNotificationTime(LocalDate date, LocalTime notificationTime);
}
