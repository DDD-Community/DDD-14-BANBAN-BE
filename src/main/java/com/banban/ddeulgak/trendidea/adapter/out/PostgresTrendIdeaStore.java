package com.banban.ddeulgak.trendidea.adapter.out;

import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas.PopularKeywords;
import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas.Response;
import com.banban.ddeulgak.trendidea.application.port.out.TrendIdeaStore;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

@Repository
class PostgresTrendIdeaStore implements TrendIdeaStore {
  private final JdbcTemplate jdbc;
  private final JsonMapper json;

  PostgresTrendIdeaStore(JdbcTemplate jdbc, JsonMapper json) {
    this.jdbc = jdbc;
    this.json = json;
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

  @Override
  public List<Response> between(LocalDate from, LocalDate to) {
    return jdbc.query(
        """
        SELECT payload FROM trend_idea_snapshot
        WHERE run_date >= ? AND run_date < ?
        ORDER BY run_date DESC, category_id, idea_type
        """,
        (result, row) -> json.readValue(result.getString("payload"), Response.class),
        from,
        to);
  }

  @Override
  public Optional<PopularKeywords> latestPopularKeywords() {
    return jdbc
        .query(
            """
            SELECT payload FROM trend_keyword_snapshot ORDER BY run_date DESC LIMIT 1
            """,
            (result, row) -> json.readValue(result.getString("payload"), PopularKeywords.class))
        .stream()
        .findFirst();
  }

  @Override
  public Optional<Response> latest(int categoryId, String ideaType) {
    return jdbc
        .query(
            """
            SELECT payload FROM trend_idea_snapshot
            WHERE category_id = ? AND idea_type IN (?, 'LEGACY')
              AND run_date <= (now() AT TIME ZONE 'Asia/Seoul')::date
            ORDER BY run_date DESC, (idea_type = 'LEGACY') LIMIT 1
            """,
            (result, row) -> json.readValue(result.getString("payload"), Response.class),
            categoryId,
            ideaType)
        .stream()
        .findFirst();
  }

  @Override
  public Optional<Response> find(int categoryId, LocalDate date, String ideaType) {
    return jdbc
        .query(
            """
            SELECT payload FROM trend_idea_snapshot
            WHERE category_id = ? AND run_date = ? AND idea_type IN (?, 'LEGACY')
              AND run_date <= (now() AT TIME ZONE 'Asia/Seoul')::date
            ORDER BY (idea_type = 'LEGACY') LIMIT 1
            """,
            (result, row) -> json.readValue(result.getString("payload"), Response.class),
            categoryId,
            date,
            ideaType)
        .stream()
        .findFirst();
  }
}
