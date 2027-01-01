package com.banban.ddeulgak.reaction.adapter.in;

import com.banban.ddeulgak.reaction.application.port.in.IdeaReactions;
import com.banban.ddeulgak.reaction.application.port.in.IdeaReactions.Idea;
import com.banban.ddeulgak.reaction.application.port.in.IdeaReactions.Reaction;
import com.banban.ddeulgak.reaction.application.port.in.IdeaReactions.Type;
import io.swagger.v3.oas.annotations.Operation;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/trend-ideas/card-news/reactions")
@RequiredArgsConstructor
class IdeaReactionController {
  private final IdeaReactions reactions;

  @GetMapping
  @Operation(
      summary = "아이디어 하트 조회",
      description = "유저로(USER)·빌더로(BUILDER) 하트별 개수와 내가 눌렀는지 여부를 반환합니다.")
  Map<Type, Reaction> find(
      @AuthenticationPrincipal Jwt jwt,
      @RequestParam int categoryId,
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
      @RequestParam int rank) {
    return reactions.find(userId(jwt), new Idea(categoryId, date, rank));
  }

  @PutMapping("/{type}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @Operation(summary = "아이디어 하트 추가")
  void add(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable Type type,
      @RequestParam int categoryId,
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
      @RequestParam int rank) {
    reactions.add(userId(jwt), new Idea(categoryId, date, rank), type);
  }

  @DeleteMapping("/{type}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @Operation(summary = "아이디어 하트 취소")
  void remove(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable Type type,
      @RequestParam int categoryId,
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
      @RequestParam int rank) {
    reactions.remove(userId(jwt), new Idea(categoryId, date, rank), type);
  }

  private static UUID userId(Jwt jwt) {
    return UUID.fromString(jwt.getSubject());
  }
}
