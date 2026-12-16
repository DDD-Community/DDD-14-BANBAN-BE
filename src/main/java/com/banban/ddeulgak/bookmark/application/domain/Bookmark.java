package com.banban.ddeulgak.bookmark.application.domain;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record Bookmark(
    UUID id,
    UUID userId,
    int categoryId,
    LocalDate runDate,
    int rank,
    String ideaType,
    String content,
    Instant savedAt) {

  public static Bookmark create(
      UUID userId, int categoryId, LocalDate runDate, int rank, String ideaType, String content) {
    return new Bookmark(null, userId, categoryId, runDate, rank, ideaType, content, null);
  }
}
