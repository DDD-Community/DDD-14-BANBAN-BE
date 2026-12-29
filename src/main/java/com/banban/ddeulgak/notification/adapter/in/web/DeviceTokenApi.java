package com.banban.ddeulgak.notification.adapter.in.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.oauth2.jwt.Jwt;

@Tag(name = "기기 토큰", description = "푸시 알림을 받을 기기 등록, 삭제")
interface DeviceTokenApi {

  @Operation(summary = "기기 토큰 등록", description = "푸시 알림을 받을 기기의 FCM 토큰을 등록합니다.")
  @ApiResponse(responseCode = "204", description = "등록 성공")
  @ApiResponse(responseCode = "400", description = "INVALID_INPUT")
  @ApiResponse(responseCode = "401", description = "인증 실패")
  void register(@Parameter(hidden = true) Jwt jwt, RegisterDeviceTokenRequest request);

  @Operation(summary = "기기 토큰 삭제", description = "등록한 기기의 FCM 토큰을 삭제합니다.")
  @ApiResponse(responseCode = "204", description = "삭제 성공")
  @ApiResponse(responseCode = "400", description = "INVALID_INPUT")
  @ApiResponse(responseCode = "401", description = "인증 실패")
  void delete(
      @Parameter(hidden = true) Jwt jwt,
      @Parameter(description = "삭제할 FCM 등록 토큰", example = "fGq3x9Zk...:APA91bH...") String token);
}
