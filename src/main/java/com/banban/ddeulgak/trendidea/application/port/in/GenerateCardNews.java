package com.banban.ddeulgak.trendidea.application.port.in;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface GenerateCardNews {
  Listing list(int categoryId);

  List<RecentIdea> recent(LocalDate today);

  Optional<Result> find(int categoryId, LocalDate date, int rank);

  record Result(
      int categoryId,
      String categoryName,
      LocalDate date,
      TrendIdeas.Card card,
      CardNews cardNews,
      String imageUrl) {}

  record Listing(int categoryId, String categoryName, LocalDate date, List<Summary> cards) {}

  record Summary(
      int rank,
      String keyword,
      String title,
      String imageKey,
      String imageUrl,
      String hook,
      String keywordSource) {}

  record RecentIdea(
      int categoryId,
      String categoryName,
      LocalDate date,
      int rank,
      String keyword,
      String ideaName,
      String solution) {}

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
      int weekends,
      String description,
      String happening,
      String pain,
      String solution) {

    public CardNewsIdea withImageKey(String imageKey) {
      return new CardNewsIdea(
          keyword,
          imageKey,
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
          weekends,
          description,
          happening,
          pain,
          solution);
    }
  }

  record Feature(String name, String desc, String reason) {}

  record Slide(String heading, String body) {}
}
