package com.banban.ddeulgak.notification.application.domain;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class NewIdeasMessage {

  static final String TITLE = "오늘의 새 아이디어";
  static final String TYPE = "DAILY_IDEA";

  private NewIdeasMessage() {}

  public static Optional<PushMessage> of(LocalDate date, List<String> ideaNames) {
    if (ideaNames.isEmpty()) {
      return Optional.empty();
    }
    String first = ideaNames.getFirst();
    int others = ideaNames.size() - 1;
    String body = others == 0 ? first + " 아이디어가 도착했어요" : first + " 외 " + others + "개의 아이디어가 도착했어요";
    return Optional.of(new PushMessage(TITLE, body, Map.of("type", TYPE, "date", date.toString())));
  }
}
