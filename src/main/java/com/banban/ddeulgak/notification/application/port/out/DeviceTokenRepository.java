package com.banban.ddeulgak.notification.application.port.out;

import com.banban.ddeulgak.notification.application.domain.DeviceToken;
import java.util.UUID;

public interface DeviceTokenRepository {

  void save(DeviceToken deviceToken);

  void deleteByUserIdAndToken(UUID userId, String token);
}
