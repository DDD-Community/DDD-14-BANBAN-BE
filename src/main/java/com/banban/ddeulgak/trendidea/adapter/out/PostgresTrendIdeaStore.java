package com.banban.ddeulgak.trendidea.adapter.out;

import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas.PopularKeywords;
import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas.Response;
import com.banban.ddeulgak.trendidea.application.port.out.TrendIdeaAnalyzer.RecentIdea;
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
        INSERT INTO trend_idea_snapshot (category_id, run_date, idea_type, payload)
        VALUES (?, ?, ?, CAST(? AS jsonb))
        ON CONFLICT (category_id, run_date, idea_type) DO UPDATE SET payload = EXCLUDED.payload
        """,
        response.categoryId(),
        response.date(),
        response.ideaType(),
        json.writeValueAsString(response));
  }

  @Override
  @Transactional
  public void saveAll(List<Response> responses) {
    for (Response response : responses) {
      claim(response.date());
      save(response);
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
  public void savePopularKeywords(PopularKeywords keywords) {
    jdbc.update(
        """
        INSERT INTO trend_keyword_snapshot (run_date, payload)
        VALUES (?, CAST(? AS jsonb))
        ON CONFLICT (run_date) DO UPDATE SET payload = EXCLUDED.payload
        """,
        keywords.date(),
        json.writeValueAsString(keywords));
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
  public List<String> recentKeywords(int categoryId, LocalDate before) {
    return jdbc.query(
        """
        SELECT keyword FROM (
          SELECT term.value AS keyword, run_date, 0 AS source_order, term.ordinality AS position
          FROM trend_keyword_snapshot
          CROSS JOIN LATERAL jsonb_array_elements(payload -> 'categories') AS category
          CROSS JOIN LATERAL jsonb_array_elements_text(category -> 'keywords')
              WITH ORDINALITY AS term(value, ordinality)
          WHERE run_date < ? AND (category ->> 'categoryId')::int = ?
          UNION ALL
          SELECT item.card ->> 'keyword', run_date, 1, item.position
          FROM trend_idea_snapshot
          CROSS JOIN LATERAL jsonb_array_elements(payload -> 'cards')
              WITH ORDINALITY AS item(card, position)
          WHERE run_date < ? AND category_id = ?
        ) AS history
        WHERE keyword IS NOT NULL AND btrim(keyword) <> ''
        GROUP BY keyword
        ORDER BY min(source_order), max(run_date) DESC, min(position), keyword
        LIMIT 5
        """,
        (result, row) -> result.getString("keyword"),
        before,
        categoryId,
        before,
        categoryId);
  }

  @Override
  public List<RecentIdea> recentIdeas(int categoryId, String ideaType, LocalDate before) {
    return jdbc
        .query(
            """
            SELECT payload FROM trend_idea_snapshot
            WHERE category_id = ? AND idea_type = ? AND run_date >= ? AND run_date < ?
            ORDER BY run_date DESC
            """,
            (result, row) -> json.readValue(result.getString("payload"), Response.class),
            categoryId,
            ideaType,
            before.minusDays(7),
            before)
        .stream()
        .flatMap(response -> response.cards().stream())
        .map(card -> {
          var cardIdea = card.cardNews() == null ? null : card.cardNews().idea();
          return new RecentIdea(
              card.keyword(),
              cardIdea == null ? card.idea() : cardIdea.idea_name(),
              cardIdea == null ? null : cardIdea.hook());
        })
        .distinct()
        .toList();
  }

  @Override
  public Optional<Response> previousCards(int categoryId, String ideaType, LocalDate before) {
    return jdbc
        .query(
            """
            SELECT payload FROM trend_idea_snapshot
            WHERE category_id = ? AND idea_type = ? AND run_date < ?
              AND jsonb_array_length(payload -> 'cards') > 0
            ORDER BY (jsonb_array_length(payload -> 'cards') >= 3) DESC, run_date DESC
            LIMIT 1
            """,
            (result, row) -> json.readValue(result.getString("payload"), Response.class),
            categoryId,
            ideaType,
            before)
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
