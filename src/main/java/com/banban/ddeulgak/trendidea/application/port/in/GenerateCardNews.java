package com.banban.ddeulgak.trendidea.application.port.in;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface GenerateCardNews {
  Listing list(UUID userId, int categoryId);

  Optional<Result> find(UUID userId, int categoryId, LocalDate date, int rank);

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

    public CardNewsIdea(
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
      this(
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
          weekends,
          null,
          null,
          null,
          null);
    }

    public static CardNewsIdea fromArticle(
        String keyword,
        String description,
        String hook,
        String ideaName,
        String happening,
        List<Integer> picks,
        String target,
        String pain,
        String solution,
        List<Feature> features) {
      return new CardNewsIdea(
          keyword,
          null,
          hook,
          null,
          null,
          ideaName,
          null,
          null,
          null,
          null,
          null,
          picks,
          null,
          target,
          features,
          0,
          description,
          happening,
          pain,
          solution);
    }

    public CardNewsIdea withPicks(List<Integer> picks) {
      return withImageAndPicks(image_key, picks);
    }

    public CardNewsIdea withImageKey(String imageKey) {
      return withImageAndPicks(imageKey, picks);
    }

    private CardNewsIdea withImageAndPicks(String imageKey, List<Integer> picks) {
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

  record Feature(String name, String desc, String reason) {
    public Feature(String name, String desc) {
      this(name, desc, null);
    }
  }

  record Slide(String heading, String body) {}
}
