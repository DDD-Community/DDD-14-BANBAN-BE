package com.banban.ddeulgak.trendidea.adapter.out;

import com.banban.ddeulgak.trendidea.application.domain.RecentIdeaCard;
import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas.Card;
import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas.Response;
import com.banban.ddeulgak.trendidea.application.port.out.IdeaCalendar;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

@Repository
class PostgresIdeaCalendar implements IdeaCalendar {
  private final JdbcTemplate jdbc;
  private final JsonMapper json;

  PostgresIdeaCalendar(JdbcTemplate jdbc, JsonMapper json) {
    this.jdbc = jdbc;
    this.json = json;
  }

  @Override
  public Set<LocalDate> preparedDates(LocalDate from, LocalDate to) {
    return Set.copyOf(
        jdbc.queryForList(
            """
            SELECT DISTINCT run_date FROM trend_idea_snapshot
            WHERE idea_type = 'LEGACY' AND run_date >= ? AND run_date < ?
            """,
            LocalDate.class,
            from,
            to));
  }

  @Override
  public List<RecentIdeaCard> cards(LocalDate from, LocalDate to) {
    return jdbc
        .query(
            """
            SELECT payload FROM trend_idea_snapshot
            WHERE run_date >= ? AND run_date < ?
            ORDER BY run_date DESC, category_id, idea_type
            """,
            (result, row) -> json.readValue(result.getString("payload"), Response.class),
            from,
            to)
        .stream()
        .flatMap(response -> response.cards().stream())
        .map(PostgresIdeaCalendar::recentCard)
        .toList();
  }

  private static RecentIdeaCard recentCard(Card card) {
    var idea = card.cardNews() == null ? null : card.cardNews().idea();
    return new RecentIdeaCard(
        card.keyword(),
        idea == null ? card.idea() : idea.idea_name(),
        card.painPoints(),
        card.idea());
  }

  @Override
  public Set<String> sourceUrls(LocalDate from, LocalDate to) {
    return Set.copyOf(
        jdbc.queryForList(
            """
            SELECT DISTINCT source ->> 'url' FROM trend_idea_snapshot
            CROSS JOIN LATERAL jsonb_path_query(payload, '$.cards[*].sources[*]') AS source
            WHERE run_date >= ? AND run_date < ? AND source ->> 'url' IS NOT NULL
            """,
            String.class,
            from,
            to));
  }

  @Override
  @Transactional
  public void save(List<Response> responses) {
    for (Response response : responses) {
      jdbc.update(
          "INSERT INTO trend_idea_batch (run_date) VALUES (?) ON CONFLICT DO NOTHING",
          response.date());
      jdbc.update(
          """
          INSERT INTO trend_idea_snapshot (category_id, run_date, idea_type, payload)
          VALUES (?, ?, ?, CAST(? AS jsonb))
          """,
          response.categoryId(),
          response.date(),
          response.ideaType(),
          json.writeValueAsString(response));
    }
  }
}
