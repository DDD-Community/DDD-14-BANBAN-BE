package com.banban.ddeulgak.notification.application.service;

import com.banban.ddeulgak.notification.application.domain.PushMessage;
import com.banban.ddeulgak.notification.application.port.out.DeviceTokenRepository;
import com.banban.ddeulgak.notification.application.port.out.PushResult;
import com.banban.ddeulgak.notification.application.port.out.PushSender;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class PushDelivery {

  private final DeviceTokenRepository deviceTokenRepository;
  private final PushSender pushSender;

  void deliver(UUID userId, PushMessage message) {
    List<String> tokens = deviceTokenRepository.findTokensByUserId(userId);
    if (tokens.isEmpty()) {
      return;
    }
    PushResult result = pushSender.send(tokens, message);
    if (!result.unregisteredTokens().isEmpty()) {
      deviceTokenRepository.deleteByTokens(result.unregisteredTokens());
    }
  }
}
