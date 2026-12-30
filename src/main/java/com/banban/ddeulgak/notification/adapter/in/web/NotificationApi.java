package com.banban.ddeulgak.notification.adapter.in.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import org.springframework.security.oauth2.jwt.Jwt;

@Tag(name = "알림함", description = "받은 알림 조회, 읽음 처리")
interface NotificationApi {

  @Operation(summary = "알림 목록 조회", description = "받은 알림을 최신순으로 최대 50개 조회합니다.")
  @ApiResponse(responseCode = "200", description = "조회 성공")
  @ApiResponse(responseCode = "401", description = "인증 실패")
  NotificationsResponse list(@Parameter(hidden = true) Jwt jwt);

  @Operation(summary = "읽지 않은 알림 수 조회", description = "읽지 않은 알림 수를 조회합니다.")
  @ApiResponse(responseCode = "200", description = "조회 성공")
  @ApiResponse(responseCode = "401", description = "인증 실패")
  UnreadNotificationCountResponse unreadCount(@Parameter(hidden = true) Jwt jwt);

  @Operation(summary = "알림 읽음 처리", description = "알림 한 건을 읽음으로 표시합니다.")
  @ApiResponse(responseCode = "204", description = "처리 성공")
  @ApiResponse(responseCode = "401", description = "인증 실패")
  void read(
      @Parameter(hidden = true) Jwt jwt, @Parameter(description = "알림 ID") UUID notificationId);
}
