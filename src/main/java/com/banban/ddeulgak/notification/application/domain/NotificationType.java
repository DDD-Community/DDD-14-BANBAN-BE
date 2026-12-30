package com.banban.ddeulgak.notification.application.domain;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;

@Getter
@Accessors(fluent = true)
@RequiredArgsConstructor
public enum NotificationType {
  DAILY_IDEA("오늘의 새 아이디어");

  private final String title;
}
