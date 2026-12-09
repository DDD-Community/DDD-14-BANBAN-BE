package com.banban.ddeulgak.user.adapter.in.web;

import com.banban.ddeulgak.user.application.port.in.UserPreferenceResult;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalTime;

record UserPreferenceResponse(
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
        String ideaType,
    @Schema(description = "알림 시간 (24시간 HH:mm)", type = "string", example = "21:00")
        @JsonFormat(pattern = "HH:mm")
        LocalTime notificationTime,
    @Schema(description = "푸시 알림 여부", example = "true") boolean pushEnabled) {

  static UserPreferenceResponse from(UserPreferenceResult result) {
    return new UserPreferenceResponse(
        result.interestCategory(),
        result.ideaType(),
        result.notificationTime(),
        result.pushEnabled());
  }
}
