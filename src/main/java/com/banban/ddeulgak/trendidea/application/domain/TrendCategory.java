package com.banban.ddeulgak.trendidea.application.domain;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

public enum TrendCategory {
  DEV_AI(18, "1E5ctxoV8W7rkKPeB8_-yucN5KZGK8ITh"),
  GAME(6, "1hUrdzmC0hwL6_ibQh3FL7xkKtUnRXdV5"),
  SHOPPING_FASHION(2, "1e44jkoMlmLJRRjAyG57awQedcGLt4EHQ"),
  SPORTS(17, "13apNrZfPaFsZLP8c8Zkn4RO5KJhfxY0p"),
  ENTERTAINMENT(4, "1qEJ56XD_nl6sCOfY9-WL8lgnSAtJQine"),
  FOOD(5, "1OBSwQKBz0RUIOiIa-3l7bONYLghm5wDT");

  private final int id;
  private final String imageFileId;

  TrendCategory(int id, String imageFileId) {
    this.id = id;
    this.imageFileId = imageFileId;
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
