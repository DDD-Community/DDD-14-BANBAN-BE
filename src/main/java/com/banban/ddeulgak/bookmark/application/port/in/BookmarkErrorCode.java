package com.banban.ddeulgak.bookmark.application.port.in;

import com.banban.ddeulgak.common.domain.exception.ErrorCode;
import com.banban.ddeulgak.common.domain.exception.ErrorType;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;

@Getter
@Accessors(fluent = true)
@RequiredArgsConstructor
public enum BookmarkErrorCode implements ErrorCode {
  IDEA_NOT_FOUND(ErrorType.NOT_FOUND),
  ALREADY_BOOKMARKED(ErrorType.CONFLICT);

  private final ErrorType type;
}
