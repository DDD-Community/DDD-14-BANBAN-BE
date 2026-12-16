package com.banban.ddeulgak.trendidea.application.domain;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

public enum TrendCategory {
  DEV_AI(18, "Technology", "1E5ctxoV8W7rkKPeB8_-yucN5KZGK8ITh"),
  GAME(6, "Games", "1hUrdzmC0hwL6_ibQh3FL7xkKtUnRXdV5"),
  SHOPPING_FASHION(2, "Shopping and Fashion", "1e44jkoMlmLJRRjAyG57awQedcGLt4EHQ"),
  SPORTS(17, "Sports", "13apNrZfPaFsZLP8c8Zkn4RO5KJhfxY0p"),
  ENTERTAINMENT(4, "Entertainment", "1qEJ56XD_nl6sCOfY9-WL8lgnSAtJQine"),
  FOOD(5, "Food and Drink", "1OBSwQKBz0RUIOiIa-3l7bONYLghm5wDT");

  private final int id;
  private final String categoryName;
  private final String imageFileId;

  TrendCategory(int id, String categoryName, String imageFileId) {
    this.id = id;
    this.categoryName = categoryName;
    this.imageFileId = imageFileId;
  }

  public TrendEvidence.Category category() {
    return new TrendEvidence.Category(id, categoryName);
  }

  public static Optional<TrendCategory> fromSerpApi(int id) {
    return id == 16 ? Optional.of(SHOPPING_FASHION) : find(id);
  }

  public String imageUrl() {
    return "https://drive.google.com/file/d/" + imageFileId + "/view?usp=drive_link";
  }

  public static List<Integer> ids() {
    return Arrays.stream(values()).map(category -> category.id).toList();
  }

  public static Optional<TrendCategory> find(int id) {
    return Arrays.stream(values()).filter(category -> category.id == id).findFirst();
  }
}
