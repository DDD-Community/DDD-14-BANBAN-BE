package com.banban.ddeulgak.notification.application.domain;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public record NewIdeas(LocalDate date, String firstIdeaName, int otherCount) {

  public static Optional<NewIdeas> of(LocalDate date, List<String> ideaNames) {
    if (ideaNames.isEmpty()) {
      return Optional.empty();
    }
    return Optional.of(new NewIdeas(date, ideaNames.getFirst(), ideaNames.size() - 1));
  }

  public String summary() {
    return otherCount == 0 ? firstIdeaName : firstIdeaName + " 외 " + otherCount + "개";
  }

  public String pushBody() {
    return otherCount == 0 ? firstIdeaName + " 아이디어가 도착했어요" : summary() + "의 아이디어가 도착했어요";
  }
}
