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
  @CsvSource({"2026-12-30, 5", "2027-01-02, 2", "2027-01-03, 8", "2027-01-04, 7"})
  void preparesFromTodayThroughTheNextSunday(LocalDate today, int days) {
    PrepareIdeas ideas = mock();

    new IdeaPipelineSchedule(mock(CollectArticles.class), ideas).prepareIdeas(today);

    verify(ideas).prepare(today, days);
  }
}
