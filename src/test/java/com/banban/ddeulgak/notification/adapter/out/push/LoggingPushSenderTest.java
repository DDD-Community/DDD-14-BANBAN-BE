package com.banban.ddeulgak.notification.adapter.out.push;

import static org.assertj.core.api.Assertions.assertThat;

import com.banban.ddeulgak.notification.application.domain.PushMessage;
import com.banban.ddeulgak.notification.application.port.out.PushResult;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

@ExtendWith(OutputCaptureExtension.class)
class LoggingPushSenderTest {

  @Test
  void logsMessageAndReportsNoUnregisteredTokens(CapturedOutput output) {
    PushResult result =
        new LoggingPushSender()
            .send(
                List.of("token-1", "token-2"),
                new PushMessage(
                    "오늘의 새 아이디어", "두쫀쿠 외 2개의 아이디어가 도착했어요", Map.of("type", "DAILY_IDEA")));

    assertThat(result.unregisteredTokens()).isEmpty();
    assertThat(output)
        .contains("Push to 2 device(s)")
        .contains("두쫀쿠 외 2개의 아이디어가 도착했어요")
        .contains("type=DAILY_IDEA");
  }
}
