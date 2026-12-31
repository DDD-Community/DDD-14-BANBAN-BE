package com.banban.ddeulgak.comment.adapter.in;

import com.banban.ddeulgak.comment.application.port.in.CommentModeration;
import com.banban.ddeulgak.comment.application.port.in.CommentModeration.ReportDetail;
import com.banban.ddeulgak.comment.application.port.in.CommentModeration.ReportedComment;
import io.swagger.v3.oas.annotations.Operation;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/comments")
class CommentModerationController {
  private final CommentModeration moderation;

  CommentModerationController(CommentModeration moderation) {
    this.moderation = moderation;
  }

  @GetMapping("/reported")
  @Operation(summary = "팀용 신고 댓글 목록")
  List<ReportedComment> reported(
      @AuthenticationPrincipal Jwt jwt,
      @RequestParam(defaultValue = "0") int offset,
      @RequestParam(defaultValue = "50") int limit) {
    return moderation.reported(userId(jwt), offset, limit);
  }

  @GetMapping("/{commentId}/reports")
  @Operation(summary = "팀용 댓글 신고 사유 조회")
  List<ReportDetail> reports(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID commentId) {
    return moderation.reports(userId(jwt), commentId);
  }

  @PatchMapping("/{commentId}/visibility")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @Operation(summary = "팀용 댓글 숨김 또는 해제")
  void updateVisibility(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable UUID commentId,
      @RequestBody Visibility request) {
    if (request.hidden() == null) {
      throw new IllegalArgumentException("hidden is required");
    }
    moderation.updateVisibility(userId(jwt), commentId, request.hidden());
  }

  private static UUID userId(Jwt jwt) {
    return UUID.fromString(jwt.getSubject());
  }

  record Visibility(Boolean hidden) {}
}
