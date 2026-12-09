package com.banban.ddeulgak.user.application.port.out;

import com.banban.ddeulgak.user.application.domain.UserPreference;
import java.util.Optional;
import java.util.UUID;

public interface UserPreferenceRepository {

  UserPreference save(UserPreference preference);

  Optional<UserPreference> findByUserId(UUID userId);
}
