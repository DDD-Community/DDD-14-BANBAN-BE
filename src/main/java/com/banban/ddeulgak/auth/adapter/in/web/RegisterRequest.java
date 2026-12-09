package com.banban.ddeulgak.auth.adapter.in.web;

import com.banban.ddeulgak.auth.application.port.in.RegisterCommand;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalTime;

record RegisterRequest(
    @Schema(
            description = "소셜 로그인 제공자",
            allowableValues = {"KAKAO", "APPLE"},
            example = "KAKAO")
        @NotBlank
        String provider,
    @Schema(
            description = "login에 보냈던 id_token",
            example = "eyJraWQiOiI5ZjI1MmRhZGQ1ZjIzM2Y5M2QyZmE1MjhkMTJmZWEiLCJhbGciOiJSUzI1NiJ9...")
        @NotBlank
        String idToken,
    @Schema(
            description =
                """
                관심 분야
                - DEV_AI: 개발 · AI 도구
                - GAME: 게임
                - SHOPPING_FASHION: 쇼핑 · 패션
                - SPORTS: 스포츠
                - ENTERTAINMENT: 연예
                - FOOD: 음식
                """,
            allowableValues = {
              "DEV_AI",
              "GAME",
              "SHOPPING_FASHION",
              "SPORTS",
              "ENTERTAINMENT",
              "FOOD"
            },
            example = "DEV_AI")
        @NotBlank
        String interestCategory,
    @Schema(
            description =
                """
                관심 유형
                - MEME_TREND: 밈 · 트렌드 프로젝트
                - PRACTICAL_TOOL: 실용적인 툴
                - MONETIZATION: 수익화 아이디어
                """,
            allowableValues = {"MEME_TREND", "PRACTICAL_TOOL", "MONETIZATION"},
            example = "PRACTICAL_TOOL")
        @NotBlank
        String ideaType,
    @Schema(description = "알림 시간 (24시간 HH:mm, 정각만)", type = "string", example = "21:00")
        @NotNull
        @JsonFormat(pattern = "HH:mm")
        LocalTime notificationTime,
    @Schema(description = "푸시 알림 허용 여부 (OS 알림 권한 결과)", example = "true") @NotNull
        Boolean pushEnabled) {

  RegisterCommand toCommand() {
    return new RegisterCommand(
        provider, idToken, interestCategory, ideaType, notificationTime, pushEnabled);
  }
}
