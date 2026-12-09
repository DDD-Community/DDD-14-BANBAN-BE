package com.banban.ddeulgak.bookmark.adapter.in.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.UUID;
import org.springframework.security.oauth2.jwt.Jwt;

@Tag(name = "보관함", description = "아이디어 저장, 조회, 삭제")
interface BookmarkApi {

  @Operation(summary = "아이디어 저장", description = "트렌드 아이디어 카드를 보관함에 저장합니다.")
  @ApiResponse(responseCode = "201", description = "저장 성공")
  @ApiResponse(responseCode = "400", description = "INVALID_INPUT")
  @ApiResponse(responseCode = "401", description = "인증 실패")
  @ApiResponse(responseCode = "404", description = "IDEA_NOT_FOUND")
  @ApiResponse(responseCode = "409", description = "ALREADY_BOOKMARKED")
  SaveBookmarkResponse save(@Parameter(hidden = true) Jwt jwt, SaveBookmarkRequest request);

  @Operation(summary = "보관함 조회", description = "저장한 아이디어를 최근 저장 순으로 조회합니다.")
  @ApiResponse(responseCode = "200", description = "조회 성공")
  @ApiResponse(responseCode = "401", description = "인증 실패")
  BookmarksResponse list(@Parameter(hidden = true) Jwt jwt);

  @Operation(summary = "아이디어 삭제", description = "선택한 아이디어를 보관함에서 삭제합니다.")
  @ApiResponse(responseCode = "204", description = "삭제 성공")
  @ApiResponse(responseCode = "400", description = "INVALID_INPUT")
  @ApiResponse(responseCode = "401", description = "인증 실패")
  void delete(
      @Parameter(hidden = true) Jwt jwt,
      @Parameter(description = "삭제할 보관함 ID", example = "[\"0193a5b2-7c4e-7d21-9f3a-2b8c4e6d1f0a\"]")
          List<UUID> ids);
}
