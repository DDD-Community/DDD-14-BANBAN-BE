package com.banban.ddeulgak.notification.adapter.out.persistence.devicetoken;

import com.banban.ddeulgak.notification.application.domain.DeviceToken;
import com.banban.ddeulgak.notification.application.port.out.DeviceTokenRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class DeviceTokenPersistenceAdapter implements DeviceTokenRepository {

  private final DeviceTokenJpaRepository deviceTokenJpaRepository;

  @Override
  public void save(DeviceToken deviceToken) {
    deviceTokenJpaRepository.upsert(
        deviceToken.userId(), deviceToken.token(), deviceToken.platform().name());
  }

  @Override
  public void deleteByUserIdAndToken(UUID userId, String token) {
    deviceTokenJpaRepository.deleteByUserIdAndToken(userId, token);
  }

  @Override
  public List<String> findTokensByUserId(UUID userId) {
    return deviceTokenJpaRepository.findTokensByUserId(userId);
  }

  @Override
  public void deleteByTokens(List<String> tokens) {
    deviceTokenJpaRepository.deleteByTokens(tokens);
  }

  @Override
  public void deleteByUserId(UUID userId) {
    deviceTokenJpaRepository.deleteByUserId(userId);
  }
}
