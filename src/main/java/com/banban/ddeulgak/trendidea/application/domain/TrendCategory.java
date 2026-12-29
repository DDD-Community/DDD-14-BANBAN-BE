package com.banban.ddeulgak.trendidea.application.domain;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

public enum TrendCategory {
  DEV_AI(
      18,
      "Technology",
      "기술",
      "1E5ctxoV8W7rkKPeB8_-yucN5KZGK8ITh",
      List.of("AI 도구", "개발자 도구", "소프트웨어 업데이트")),
  GAME(6, "Games", "게임", "1hUrdzmC0hwL6_ibQh3FL7xkKtUnRXdV5", List.of("게임 신작", "게임 업데이트", "게임 출시")),
  SHOPPING_FASHION(
      2,
      "Shopping and Fashion",
      "패션",
      "1e44jkoMlmLJRRjAyG57awQedcGLt4EHQ",
      List.of("패션 신상품", "뷰티 신제품", "브랜드 팝업")),
  SPORTS(
      17,
      "Sports",
      "스포츠",
      "13apNrZfPaFsZLP8c8Zkn4RO5KJhfxY0p",
      List.of("스포츠 경기", "프로야구 소식", "축구 경기")),
  ENTERTAINMENT(
      4,
      "Entertainment",
      "연예",
      "1qEJ56XD_nl6sCOfY9-WL8lgnSAtJQine",
      List.of("드라마 신작", "영화 개봉", "가요 신곡")),
  FOOD(
      5,
      "Food and Drink",
      "음식",
      "1OBSwQKBz0RUIOiIa-3l7bONYLghm5wDT",
      List.of("편의점 신상 음식", "식품 신제품", "맛집 신메뉴")),
  ETC(99, "Etc", "기타", null, List.of());

  private final int id;
  private final String categoryName;
  private final String searchLabel;
  private final String imageFileId;
  private final List<String> supplementQueries;

  TrendCategory(
      int id,
      String categoryName,
      String searchLabel,
      String imageFileId,
      List<String> supplementQueries) {
    this.id = id;
    this.categoryName = categoryName;
    this.searchLabel = searchLabel;
    this.imageFileId = imageFileId;
    this.supplementQueries = supplementQueries;
  }

  public TrendEvidence.Category category() {
    return new TrendEvidence.Category(id, categoryName);
  }

  public static Optional<TrendCategory> fromSerpApi(int id) {
    return id == 16 ? Optional.of(SHOPPING_FASHION) : find(id);
  }

  public String searchLabel() {
    return searchLabel;
  }

  public List<String> supplementQueries() {
    return supplementQueries;
  }

  public String imageUrl() {
    return imageFileId == null
        ? null
        : "https://drive.google.com/file/d/" + imageFileId + "/view?usp=drive_link";
  }

  public static List<Integer> ids() {
    return Arrays.stream(values())
        .filter(category -> category != ETC)
        .map(category -> category.id)
        .toList();
  }

  public static Optional<TrendCategory> find(int id) {
    return Arrays.stream(values()).filter(category -> category.id == id).findFirst();
  }
}
