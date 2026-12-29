package com.banban.ddeulgak.trendidea.adapter.in;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.banban.ddeulgak.trendidea.application.port.in.CollectArticles;
import com.banban.ddeulgak.trendidea.application.port.in.PrepareIdeas;
import java.time.LocalDate;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class IdeaPipelineScheduleTest {
  @ParameterizedTest
  @CsvSource({
    "2026-12-30, 2026-12-31, 4",
    "2027-01-02, 2027-01-03, 1",
    "2027-01-03, 2027-01-04, 7",
    "2027-01-04, 2027-01-05, 6"
  })
  void preparesFromTomorrowThroughTheComingSunday(LocalDate today, LocalDate startDate, int days) {
    PrepareIdeas ideas = mock();

    new IdeaPipelineSchedule(mock(CollectArticles.class), ideas).prepareIdeas(today);

    verify(ideas).prepare(startDate, days);
  }
}
