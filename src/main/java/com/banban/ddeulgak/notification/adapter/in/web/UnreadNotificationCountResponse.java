package com.banban.ddeulgak.notification.adapter.in.web;

import io.swagger.v3.oas.annotations.media.Schema;

record UnreadNotificationCountResponse(
    @Schema(description = "읽지 않은 알림 수", example = "2") long count) {}
