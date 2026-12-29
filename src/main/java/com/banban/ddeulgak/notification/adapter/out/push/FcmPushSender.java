package com.banban.ddeulgak.notification.adapter.out.push;

import com.banban.ddeulgak.notification.application.domain.PushMessage;
import com.banban.ddeulgak.notification.application.port.out.PushResult;
import com.banban.ddeulgak.notification.application.port.out.PushSender;
import com.google.firebase.messaging.BatchResponse;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.FirebaseMessagingException;
import com.google.firebase.messaging.MessagingErrorCode;
import com.google.firebase.messaging.MulticastMessage;
import com.google.firebase.messaging.Notification;
import com.google.firebase.messaging.SendResponse;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "fcm.enabled", havingValue = "true")
class FcmPushSender implements PushSender {

  static final int MAX_TOKENS_PER_REQUEST = 500;

  private final FirebaseMessaging firebaseMessaging;

  @Override
  public PushResult send(List<String> tokens, PushMessage message) {
    List<String> unregisteredTokens = new ArrayList<>();
    for (int from = 0; from < tokens.size(); from += MAX_TOKENS_PER_REQUEST) {
      List<String> chunk =
          tokens.subList(from, Math.min(from + MAX_TOKENS_PER_REQUEST, tokens.size()));
      try {
        BatchResponse response =
            firebaseMessaging.sendEachForMulticast(toMulticast(chunk, message));
        unregisteredTokens.addAll(unregistered(chunk, response));
      } catch (FirebaseMessagingException e) {
        log.error("FCM request failed for {} device(s) ({})", chunk.size(), e.getMessage());
      }
    }
    return new PushResult(unregisteredTokens);
  }

  private static MulticastMessage toMulticast(List<String> tokens, PushMessage message) {
    return MulticastMessage.builder()
        .addAllTokens(tokens)
        .setNotification(
            Notification.builder().setTitle(message.title()).setBody(message.body()).build())
        .putAllData(message.data())
        .build();
  }

  private static List<String> unregistered(List<String> tokens, BatchResponse response) {
    List<String> unregisteredTokens = new ArrayList<>();
    List<SendResponse> responses = response.getResponses();
    for (int i = 0; i < responses.size(); i++) {
      SendResponse sendResponse = responses.get(i);
      if (sendResponse.isSuccessful()) {
        continue;
      }
      FirebaseMessagingException exception = sendResponse.getException();
      if (exception.getMessagingErrorCode() == MessagingErrorCode.UNREGISTERED) {
        unregisteredTokens.add(tokens.get(i));
      } else {
        log.warn(
            "FCM send failed ({}, {})", exception.getMessagingErrorCode(), exception.getMessage());
      }
    }
    return unregisteredTokens;
  }
}
