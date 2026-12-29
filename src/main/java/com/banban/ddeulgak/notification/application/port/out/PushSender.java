package com.banban.ddeulgak.notification.application.port.out;

import com.banban.ddeulgak.notification.application.domain.PushMessage;
import java.util.List;

public interface PushSender {

  PushResult send(List<String> tokens, PushMessage message);
}
