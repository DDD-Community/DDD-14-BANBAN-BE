package com.banban.ddeulgak.bookmark.adapter.in.web;

import com.banban.ddeulgak.bookmark.application.port.in.SaveBookmarkCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.LocalDate;
import java.util.UUID;

record SaveBookmarkRequest(
    @Schema(description = "trend-ideas 응답의 categoryId", example = "18") @NotNull @Positive
        Integer categoryId,
    @Schema(description = "trend-ideas 응답의 date", example = "2026-12-01") @NotNull LocalDate date,
    @Schema(description = "trend-ideas 응답 카드의 aiAnalysis.rank", example = "1") @NotNull @Positive
        Integer rank) {

  SaveBookmarkCommand toCommand(UUID userId) {
    return new SaveBookmarkCommand(userId, categoryId, date, rank);
  }
}
