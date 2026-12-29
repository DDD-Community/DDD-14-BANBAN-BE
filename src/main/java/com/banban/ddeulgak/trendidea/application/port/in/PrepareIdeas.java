package com.banban.ddeulgak.trendidea.application.port.in;

import java.time.LocalDate;

public interface PrepareIdeas {
  void prepare(LocalDate startDate, int days);
}
