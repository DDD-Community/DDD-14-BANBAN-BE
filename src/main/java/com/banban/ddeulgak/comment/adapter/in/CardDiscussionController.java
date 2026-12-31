package com.banban.ddeulgak.comment.adapter.in;

import com.banban.ddeulgak.comment.application.port.in.CardDiscussion;
import com.banban.ddeulgak.comment.application.port.in.CardDiscussion.AuthoredComment;
import com.banban.ddeulgak.comment.application.port.in.CardDiscussion.BlockedUser;
import com.banban.ddeulgak.comment.application.port.in.CardDiscussion.Comment;
import io.swagger.v3.oas.annotations.Operation;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
class CardDiscussionController {
  private static final String CARD_COMMENTS = "/trend-ideas/card-news/comments";
  private static final String COMMENT = "/comments/{commentId}";
  private static final String BLOCKS = "/users/me/blocks";
  private final CardDiscussion discussion;

  @GetMapping("/users/me/comments")
  @Operation(summary = "내 댓글과 답글 조회", description = "내가 작성한 댓글과 답글을 최신순으로 반환합니다.")
  List<AuthoredComment> myComments(@AuthenticationPrincipal Jwt jwt) {
    return discussion.listMine(userId(jwt));
  }

  @DeleteMapping("/users/me/comments")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @Operation(summary = "선택한 내 댓글과 답글 일괄 삭제", description = "ids에 최대 100개의 댓글 ID를 전달합니다.")
  void deleteMyComments(@AuthenticationPrincipal Jwt jwt, @RequestParam List<UUID> ids) {
    discussion.deleteMine(userId(jwt), ids);
  }

  @GetMapping(CARD_COMMENTS)
  @Operation(summary = "카드 댓글과 답글 조회", description = "답글은 parentId로 원댓글과 연결합니다.")
  List<Comment> comments(
      @AuthenticationPrincipal Jwt jwt,
      @RequestParam int categoryId,
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
      @RequestParam int rank) {
    return discussion.list(userId(jwt), categoryId, date, rank);
  }

  @PostMapping(CARD_COMMENTS)
  @ResponseStatus(HttpStatus.CREATED)
  @Operation(summary = "카드 댓글 또는 답글 작성", description = "답글을 작성할 때 원댓글 ID를 parentId로 전달합니다.")
  Comment post(
      @AuthenticationPrincipal Jwt jwt,
      @RequestParam int categoryId,
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
      @RequestParam int rank,
      @RequestBody PostComment request) {
    return discussion.post(userId(jwt), categoryId, date, rank, request.parentId(), request.body());
  }

  @PatchMapping(COMMENT)
  @Operation(summary = "내 댓글 또는 답글 수정")
  Comment edit(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable UUID commentId,
      @RequestBody EditComment request) {
    return discussion.edit(userId(jwt), commentId, request.body());
  }

  @DeleteMapping(COMMENT)
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @Operation(summary = "내 댓글 또는 답글 삭제")
  void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID commentId) {
    discussion.delete(userId(jwt), commentId);
  }

  @PutMapping(COMMENT + "/heart")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @Operation(summary = "댓글 하트 추가")
  void heart(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID commentId) {
    discussion.heart(userId(jwt), commentId);
  }

  @DeleteMapping(COMMENT + "/heart")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @Operation(summary = "댓글 하트 취소")
  void removeHeart(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID commentId) {
    discussion.removeHeart(userId(jwt), commentId);
  }

  @PostMapping(COMMENT + "/reports")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @Operation(summary = "댓글 신고")
  void report(
      @AuthenticationPrincipal Jwt jwt, @PathVariable UUID commentId, @RequestBody Report request) {
    discussion.report(userId(jwt), commentId, request.reason());
  }

  @GetMapping(BLOCKS)
  @Operation(summary = "차단한 사용자 목록")
  List<BlockedUser> blocks(@AuthenticationPrincipal Jwt jwt) {
    return discussion.blocks(userId(jwt));
  }

  @PutMapping(BLOCKS + "/{targetId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @Operation(summary = "사용자 차단")
  void block(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID targetId) {
    discussion.block(userId(jwt), targetId);
  }

  @DeleteMapping(BLOCKS + "/{targetId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @Operation(summary = "사용자 차단 해제")
  void unblock(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID targetId) {
    discussion.unblock(userId(jwt), targetId);
  }

  private static UUID userId(Jwt jwt) {
    return UUID.fromString(jwt.getSubject());
  }

  record PostComment(String body, UUID parentId) {}

  record EditComment(String body) {}

  record Report(String reason) {}
}
