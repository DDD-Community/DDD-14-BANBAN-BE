package com.banban.ddeulgak.user.adapter.in.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.oauth2.jwt.Jwt;

@Tag(name = "사용자 설정", description = "알림 시간, 새 아이디어 알림, 답글 알림")
interface UserPreferenceApi {

  @Operation(summary = "내 설정 조회", description = "내 알림 시간과 알림 여부를 조회합니다.")
  @ApiResponse(responseCode = "200", description = "조회 성공")
  @ApiResponse(responseCode = "401", description = "인증 실패")
  @ApiResponse(responseCode = "404", description = "USER_NOT_FOUND")
  UserPreferenceResponse get(@Parameter(hidden = true) Jwt jwt);

  @Operation(summary = "내 설정 수정", description = "내 알림 시간과 알림 여부를 수정합니다. 알림 시간 변경은 다음 날부터 적용됩니다.")
  @ApiResponse(responseCode = "200", description = "수정 성공")
  @ApiResponse(responseCode = "400", description = "INVALID_INPUT")
  @ApiResponse(responseCode = "401", description = "인증 실패")
  @ApiResponse(responseCode = "404", description = "USER_NOT_FOUND")
  UserPreferenceResponse update(
      @Parameter(hidden = true) Jwt jwt, UpdateUserPreferenceRequest request);
}
