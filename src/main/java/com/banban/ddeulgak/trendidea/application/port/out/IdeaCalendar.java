package com.banban.ddeulgak.trendidea.application.port.out;

import com.banban.ddeulgak.trendidea.application.domain.RecentIdeaCard;
import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas.Response;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

public interface IdeaCalendar {
  Set<LocalDate> preparedDates(LocalDate from, LocalDate to);

  List<RecentIdeaCard> cards(LocalDate from, LocalDate to);

  Set<String> sourceUrls(LocalDate from, LocalDate to);

  void save(List<Response> responses);
}
