package com.banban.ddeulgak.bookmark.adapter.in.web;

import com.banban.ddeulgak.bookmark.application.port.in.SaveBookmarkCommand;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.LocalDate;
import java.util.UUID;

record SaveBookmarkRequest(
    @NotNull @Positive Integer categoryId,
    @NotNull LocalDate date,
    @NotNull @Positive Integer rank) {

  SaveBookmarkCommand toCommand(UUID userId) {
    return new SaveBookmarkCommand(userId, categoryId, date, rank);
  }
}
