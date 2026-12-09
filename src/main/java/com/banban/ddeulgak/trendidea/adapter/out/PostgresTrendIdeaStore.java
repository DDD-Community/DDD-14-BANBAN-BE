package com.banban.ddeulgak.trendidea.adapter.out;

import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas.Response;
import com.banban.ddeulgak.trendidea.application.port.out.TrendIdeaStore;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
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
  public boolean claim(LocalDate date) {
    return jdbc.update(
            """
            INSERT INTO trend_idea_batch (run_date) VALUES (?)
            ON CONFLICT (run_date) DO NOTHING
            """,
            date)
        == 1;
  }

  @Override
  public void save(Response response) {
    jdbc.update(
        """
        INSERT INTO trend_idea_snapshot (category_id, run_date, payload)
        VALUES (?, ?, CAST(? AS jsonb))
        ON CONFLICT (category_id, run_date) DO UPDATE SET payload = EXCLUDED.payload
        """,
        response.categoryId(),
        response.date(),
        json.writeValueAsString(response));
  }

  @Override
  public Optional<Response> latest(int categoryId) {
    return jdbc
        .query(
            """
            SELECT payload FROM trend_idea_snapshot
            WHERE category_id = ? ORDER BY run_date DESC LIMIT 1
            """,
            (result, row) -> json.readValue(result.getString("payload"), Response.class),
            categoryId)
        .stream()
        .findFirst();
  }

  @Override
  public Optional<Response> find(int categoryId, LocalDate date) {
    return jdbc
        .query(
            """
            SELECT payload FROM trend_idea_snapshot
            WHERE category_id = ? AND run_date = ?
            """,
            (result, row) -> json.readValue(result.getString("payload"), Response.class),
            categoryId,
            date)
        .stream()
        .findFirst();
  }
}
