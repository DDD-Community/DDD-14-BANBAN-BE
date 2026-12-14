package com.banban.ddeulgak.trendidea.application.port.in;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface GenerateCardNews {
  Listing list(int categoryId);

  Optional<Result> find(int categoryId, LocalDate date, int rank);

  record Result(
      int categoryId,
      String categoryName,
      LocalDate date,
      TrendIdeas.Card card,
      CardNews cardNews) {}

  record Listing(int categoryId, String categoryName, LocalDate date, List<Summary> cards) {}

  record Summary(int rank, String keyword, String title, String imageKey, String hook) {}

  record CardNews(String title, List<Slide> slides, CardNewsIdea idea) {}

  record CardNewsIdea(
      String keyword,
      String image_key,
      String hook,
      String main_text1,
      String main_text2,
      String idea_name,
      String one_liner,
      String reason_text1,
      String reason_text2,
      String conclusion,
      String headline,
      List<Integer> picks,
      String action_title,
      String target,
      List<Feature> features,
      int weekends) {

    public CardNewsIdea withPicks(List<Integer> picks) {
      return new CardNewsIdea(
          keyword,
          image_key,
          hook,
          main_text1,
          main_text2,
          idea_name,
          one_liner,
          reason_text1,
          reason_text2,
          conclusion,
          headline,
          picks,
          action_title,
          target,
          features,
          weekends);
    }
  }

  record Feature(String name, String desc) {}

  record Slide(String heading, String body) {}
}
