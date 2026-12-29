package com.banban.ddeulgak.trendidea.application.service;

import com.banban.ddeulgak.trendidea.application.domain.IdeaCandidate;
import com.banban.ddeulgak.trendidea.application.domain.IdeaDraft;
import com.banban.ddeulgak.trendidea.application.domain.IdeaPlan;
import com.banban.ddeulgak.trendidea.application.domain.RecentIdeaCard;
import com.banban.ddeulgak.trendidea.application.domain.TrendCategory;
import com.banban.ddeulgak.trendidea.application.port.in.GenerateCardNews.CardNews;
import com.banban.ddeulgak.trendidea.application.port.in.GenerateCardNews.CardNewsIdea;
import com.banban.ddeulgak.trendidea.application.port.in.GenerateCardNews.Feature;
import com.banban.ddeulgak.trendidea.application.port.in.GenerateCardNews.Slide;
import com.banban.ddeulgak.trendidea.application.port.in.PrepareIdeas;
import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas.Card;
import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas.Citation;
import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas.Response;
import com.banban.ddeulgak.trendidea.application.port.out.IdeaCalendar;
import com.banban.ddeulgak.trendidea.application.port.out.IdeaWriter;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
class IdeaPreparationService implements PrepareIdeas {
  private static final Logger log = LoggerFactory.getLogger(IdeaPreparationService.class);
  private static final int PERIOD_DAYS = 7;

  private final IdeaGenerationService generation;
  private final IdeaWriter writer;
  private final IdeaCalendar calendar;

  IdeaPreparationService(
      IdeaGenerationService generation, IdeaWriter writer, IdeaCalendar calendar) {
    this.generation = generation;
    this.writer = writer;
    this.calendar = calendar;
  }

  @Override
  public void prepare(LocalDate startDate, int days) {
    LocalDate endDate = startDate.plusDays(days);
    var prepared = calendar.preparedDates(startDate, endDate);
    List<LocalDate> dates =
        startDate.datesUntil(endDate).filter(date -> !prepared.contains(date)).toList();
    if (dates.isEmpty()) {
      return;
    }
    Instant now = Instant.now();
    List<IdeaCandidate> candidates =
        generation.generate(
            now.minus(Duration.ofDays(PERIOD_DAYS)),
            now,
            calendar.sourceUrls(startDate.minusDays(2 * PERIOD_DAYS), endDate));
    if (candidates.isEmpty()) {
      throw new IllegalStateException("No idea cards were generated");
    }
    List<RecentIdeaCard> recent = calendar.cards(startDate.minusDays(PERIOD_DAYS), endDate);
    List<IdeaCandidate> selected =
        IdeaPlan.select(
            candidates,
            recent,
            writer.findSimilar(cards(recent, candidates)),
            dates.size() * IdeaPlan.DAILY_COUNT);
    var plan = IdeaPlan.distribute(selected, dates.size());
    List<Response> responses = new ArrayList<>();
    for (int day = 0; day < dates.size(); day++) {
      responses.addAll(responses(dates.get(day), plan.get(day)));
    }
    calendar.save(responses);
    log.info(
        "Ideas prepared from {} for {} days: cards {}, selected {}, daily {}",
        startDate,
        dates.size(),
        candidates.size(),
        selected.size(),
        plan.stream().map(List::size).toList());
  }

  private static List<RecentIdeaCard> cards(
      List<RecentIdeaCard> recent, List<IdeaCandidate> candidates) {
    List<RecentIdeaCard> cards = new ArrayList<>(recent);
    for (IdeaCandidate candidate : candidates) {
      IdeaDraft draft = candidate.draft();
      cards.add(
          new RecentIdeaCard(draft.keyword(), draft.ideaName(), draft.pain(), draft.solution()));
    }
    return cards;
  }

  private static List<Response> responses(LocalDate date, List<IdeaCandidate> candidates) {
    return candidates.stream()
        .collect(Collectors.groupingBy(candidate -> candidate.draft().category()))
        .entrySet()
        .stream()
        .map(entry -> response(date, entry.getKey(), entry.getValue()))
        .toList();
  }

  private static Response response(
      LocalDate date, TrendCategory category, List<IdeaCandidate> candidates) {
    List<Card> cards = new ArrayList<>();
    for (IdeaCandidate candidate : candidates) {
      cards.add(card(cards.size() + 1, candidate));
    }
    return new Response(category.category().id(), category.category().name(), date, cards);
  }

  private static Card card(int rank, IdeaCandidate candidate) {
    IdeaDraft draft = candidate.draft();
    List<Citation> sources =
        candidate.articles().stream()
            .map(article ->
                new Citation("news", article.title(), null, article.url(), article.press()))
            .toList();
    return new Card(
        rank,
        draft.keyword(),
        null,
        null,
        null,
        null,
        draft.happening(),
        null,
        draft.pain(),
        draft.solution(),
        draft.target(),
        draft.features().stream().map(IdeaDraft.Feature::name).toList(),
        sources,
        cardNews(draft),
        null);
  }

  private static CardNews cardNews(IdeaDraft draft) {
    return new CardNews(
        draft.ideaName(),
        List.of(
            new Slide("무슨 일이야?", draft.happening()),
            new Slide("그래서 뭐가 불편한데?", draft.pain()),
            new Slide(draft.ideaName(), draft.solution())),
        CardNewsIdea.fromArticle(
            draft.keyword(),
            draft.description(),
            draft.hook(),
            draft.ideaName(),
            draft.happening(),
            draft.picks(),
            draft.target(),
            draft.pain(),
            draft.solution(),
            draft.features().stream()
                .map(feature -> new Feature(feature.name(), null, feature.reason()))
                .toList()));
  }
}
