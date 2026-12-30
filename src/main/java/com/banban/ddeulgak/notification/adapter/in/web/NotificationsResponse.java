package com.banban.ddeulgak.notification.adapter.in.web;

import com.banban.ddeulgak.notification.application.port.in.NotificationResult;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

record NotificationsResponse(List<Item> notifications) {

  static NotificationsResponse from(List<NotificationResult> results) {
    return new NotificationsResponse(results.stream().map(Item::from).toList());
  }

  record Item(
      @Schema(description = "알림 ID") UUID id,
      @Schema(
              description = "알림 종류",
              allowableValues = {"DAILY_IDEA", "REPLY"})
          String type,
      @Schema(description = "제목", example = "내 댓글에 답글이 달렸어요") String title,
      @Schema(
              description = "내용. DAILY_IDEA는 아이디어 요약, REPLY는 답글 본문",
              example = "저도요. 층별로 보이면 더 좋겠어요")
          String body,
      @Schema(description = "아이디어 기준일(KST)", example = "2026-12-27") LocalDate date,
      @Schema(description = "카테고리 ID. REPLY만 있음", example = "18") Integer categoryId,
      @Schema(description = "카드 순위. REPLY만 있음", example = "1") Integer rank,
      @Schema(description = "달린 답글의 댓글 ID. REPLY만 있음") UUID commentId,
      @Schema(description = "읽음 여부", example = "false") boolean read,
      @Schema(description = "알림 생성 시각") Instant createdAt) {

    static Item from(NotificationResult result) {
      return new Item(
          result.id(),
          result.type(),
          result.title(),
          result.body(),
          result.date(),
          result.categoryId(),
          result.rank(),
          result.commentId(),
          result.read(),
          result.createdAt());
    }
  }
}
