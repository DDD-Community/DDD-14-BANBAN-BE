package com.banban.ddeulgak.auth.adapter.in.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.oauth2.jwt.Jwt;

@Tag(name = "인증", description = "소셜 로그인, 가입, 토큰 재발급, 로그아웃, 탈퇴")
@SecurityRequirements
interface AuthApi {

  @Operation(summary = "소셜 로그인", description = "카카오·Apple id_token으로 로그인하고 토큰을 발급합니다.")
  @ApiResponse(responseCode = "200", description = "로그인 성공")
  @ApiResponse(responseCode = "400", description = "INVALID_INPUT")
  @ApiResponse(responseCode = "401", description = "INVALID_SOCIAL_TOKEN")
  @ApiResponse(responseCode = "404", description = "USER_NOT_REGISTERED")
  TokenResponse login(LoginRequest request);

  @Operation(summary = "가입", description = "소셜 계정으로 가입하고 토큰을 발급합니다.")
  @ApiResponse(responseCode = "201", description = "가입 성공")
  @ApiResponse(responseCode = "400", description = "INVALID_INPUT")
  @ApiResponse(responseCode = "401", description = "INVALID_SOCIAL_TOKEN")
  @ApiResponse(responseCode = "409", description = "ALREADY_REGISTERED")
  TokenResponse register(RegisterRequest request);

  @Operation(summary = "토큰 재발급", description = "refresh token으로 토큰을 새로 발급합니다.")
  @ApiResponse(responseCode = "200", description = "재발급 성공")
  @ApiResponse(responseCode = "400", description = "INVALID_INPUT")
  @ApiResponse(responseCode = "401", description = "INVALID_REFRESH_TOKEN")
  TokenResponse refresh(RefreshTokenRequest request);

  @Operation(summary = "로그아웃", description = "refresh token을 폐기합니다.")
  @ApiResponse(responseCode = "204", description = "로그아웃 성공")
  @ApiResponse(responseCode = "400", description = "INVALID_INPUT")
  void logout(LogoutRequest request);

  @Operation(summary = "탈퇴", description = "계정과 활동 내역을 삭제합니다.")
  @SecurityRequirement(name = "bearerAuth")
  @ApiResponse(responseCode = "204", description = "탈퇴 성공")
  @ApiResponse(responseCode = "400", description = "INVALID_INPUT, AUTHORIZATION_CODE_REQUIRED")
  @ApiResponse(responseCode = "401", description = "인증 실패, INVALID_SOCIAL_TOKEN")
  @ApiResponse(responseCode = "404", description = "USER_NOT_REGISTERED")
  void withdraw(@Parameter(hidden = true) Jwt jwt, WithdrawRequest request);
}
