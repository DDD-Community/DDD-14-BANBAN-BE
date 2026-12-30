package com.banban.ddeulgak.notification.application.service;

import com.banban.ddeulgak.notification.application.domain.DevicePlatform;
import com.banban.ddeulgak.notification.application.domain.DeviceToken;
import com.banban.ddeulgak.notification.application.port.in.DeleteDeviceTokenCommand;
import com.banban.ddeulgak.notification.application.port.in.DeleteDeviceTokenUseCase;
import com.banban.ddeulgak.notification.application.port.in.RegisterDeviceTokenCommand;
import com.banban.ddeulgak.notification.application.port.in.RegisterDeviceTokenUseCase;
import com.banban.ddeulgak.notification.application.port.out.DeviceTokenRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class DeviceTokenService implements RegisterDeviceTokenUseCase, DeleteDeviceTokenUseCase {

  private final DeviceTokenRepository deviceTokenRepository;

  @Override
  @Transactional
  public void register(RegisterDeviceTokenCommand command) {
    deviceTokenRepository.save(
        new DeviceToken(
            command.userId(), command.token(), DevicePlatform.valueOf(command.platform())));
  }

  @Override
  @Transactional
  public void delete(DeleteDeviceTokenCommand command) {
    deviceTokenRepository.deleteByUserIdAndToken(command.userId(), command.token());
  }
}
