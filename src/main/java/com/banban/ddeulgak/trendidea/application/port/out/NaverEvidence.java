package com.banban.ddeulgak.trendidea.application.port.out;

import com.banban.ddeulgak.trendidea.application.domain.TrendEvidence.Interest;
import com.banban.ddeulgak.trendidea.application.domain.TrendEvidence.Source;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public interface NaverEvidence {
  Map<String, List<Interest>> interest(List<String> keywords, LocalDate endDate);

  List<Source> sources(String keyword);

  List<Source> supplementSources(String keyword);

  List<Source> supplementSources(String keyword, int start);
}
