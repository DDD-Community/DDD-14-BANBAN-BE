package com.banban.ddeulgak.notification.application.port.out;

import com.banban.ddeulgak.notification.application.domain.DeviceToken;
import java.util.List;
import java.util.UUID;

public interface DeviceTokenRepository {

  void save(DeviceToken deviceToken);

  void deleteByUserIdAndToken(UUID userId, String token);

  List<String> findTokensByUserId(UUID userId);

  void deleteByTokens(List<String> tokens);

  void deleteByUserId(UUID userId);
}
