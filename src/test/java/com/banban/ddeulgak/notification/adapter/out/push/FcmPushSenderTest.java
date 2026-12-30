package com.banban.ddeulgak.notification.adapter.out.push;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.banban.ddeulgak.notification.application.domain.PushMessage;
import com.banban.ddeulgak.notification.application.port.out.PushResult;
import com.google.firebase.messaging.BatchResponse;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.FirebaseMessagingException;
import com.google.firebase.messaging.MessagingErrorCode;
import com.google.firebase.messaging.MulticastMessage;
import com.google.firebase.messaging.SendResponse;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class FcmPushSenderTest {

  static final PushMessage MESSAGE =
      new PushMessage("오늘의 새 아이디어", "두쫀쿠 재고 지도 외 2개의 아이디어가 도착했어요", Map.of("type", "DAILY_IDEA"));

  FirebaseMessaging firebaseMessaging = mock(FirebaseMessaging.class);
  FcmPushSender sender = new FcmPushSender(firebaseMessaging);

  @Test
  void reportsOnlyUnregisteredTokens() throws Exception {
    BatchResponse response =
        batch(
            succeeded(),
            failed(MessagingErrorCode.UNREGISTERED),
            failed(MessagingErrorCode.INTERNAL));
    when(firebaseMessaging.sendEachForMulticast(any(MulticastMessage.class))).thenReturn(response);

    PushResult result = sender.send(List.of("alive", "dead", "retryable"), MESSAGE);

    assertThat(result.unregisteredTokens()).containsExactly("dead");
  }

  @Test
  void splitsTokensIntoRequestsOfFiveHundred() throws Exception {
    BatchResponse empty = batch();
    when(firebaseMessaging.sendEachForMulticast(any(MulticastMessage.class))).thenReturn(empty);
    List<String> tokens = IntStream.range(0, 501).mapToObj(i -> "token-" + i).toList();

    sender.send(tokens, MESSAGE);

    verify(firebaseMessaging, times(2)).sendEachForMulticast(any(MulticastMessage.class));
  }

  @Test
  void failedRequestDoesNotStopRemainingRequests() throws Exception {
    FirebaseMessagingException requestFailure = mock(FirebaseMessagingException.class);
    BatchResponse response = batch(failed(MessagingErrorCode.UNREGISTERED));
    when(firebaseMessaging.sendEachForMulticast(any(MulticastMessage.class)))
        .thenThrow(requestFailure)
        .thenReturn(response);
    List<String> tokens = IntStream.range(0, 501).mapToObj(i -> "token-" + i).toList();

    PushResult result = sender.send(tokens, MESSAGE);

    assertThat(result.unregisteredTokens()).containsExactly("token-500");
  }

  private static BatchResponse batch(SendResponse... responses) {
    BatchResponse batch = mock(BatchResponse.class);
    when(batch.getResponses()).thenReturn(List.of(responses));
    return batch;
  }

  private static SendResponse succeeded() {
    SendResponse response = mock(SendResponse.class);
    when(response.isSuccessful()).thenReturn(true);
    return response;
  }

  private static SendResponse failed(MessagingErrorCode code) {
    FirebaseMessagingException exception = mock(FirebaseMessagingException.class);
    when(exception.getMessagingErrorCode()).thenReturn(code);
    SendResponse response = mock(SendResponse.class);
    when(response.isSuccessful()).thenReturn(false);
    when(response.getException()).thenReturn(exception);
    return response;
  }
}
