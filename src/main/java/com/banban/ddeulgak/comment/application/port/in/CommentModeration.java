package com.banban.ddeulgak.comment.application.port.in;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public interface CommentModeration {
  List<ReportedComment> reported(UUID moderatorId, int offset, int limit);

  List<ReportDetail> reports(UUID moderatorId, UUID commentId);

  void updateVisibility(UUID moderatorId, UUID commentId, boolean hidden);

  record ReportedComment(
      UUID id,
      UUID parentId,
      UUID authorId,
      String body,
      String status,
      long reportCount,
      long activeReportCount,
      OffsetDateTime lastReportedAt) {}

  record ReportDetail(String reason, OffsetDateTime createdAt, boolean active) {}
}
