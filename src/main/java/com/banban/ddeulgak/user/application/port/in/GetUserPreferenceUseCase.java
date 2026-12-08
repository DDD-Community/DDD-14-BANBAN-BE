package com.banban.ddeulgak.user.application.port.in;

import java.util.UUID;

public interface GetUserPreferenceUseCase {

  UserPreferenceResult get(UUID userId);
}
