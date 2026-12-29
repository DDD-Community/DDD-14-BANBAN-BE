package com.banban.ddeulgak.notification.adapter.out.push;

import com.banban.ddeulgak.notification.application.domain.PushMessage;
import com.banban.ddeulgak.notification.application.port.out.PushResult;
import com.banban.ddeulgak.notification.application.port.out.PushSender;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@ConditionalOnProperty(name = "fcm.enabled", havingValue = "false", matchIfMissing = true)
class LoggingPushSender implements PushSender {

  @Override
  public PushResult send(List<String> tokens, PushMessage message) {
    log.info(
        "Push to {} device(s): title={}, body={}, data={}",
        tokens.size(),
        message.title(),
        message.body(),
        message.data());
    return new PushResult(List.of());
  }
}
