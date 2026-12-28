package com.banban.ddeulgak.user.application.port.in;

import com.banban.ddeulgak.common.domain.exception.ErrorCode;
import com.banban.ddeulgak.common.domain.exception.ErrorType;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;

@Getter
@Accessors(fluent = true)
@RequiredArgsConstructor
public enum UserErrorCode implements ErrorCode {
  USER_NOT_FOUND(ErrorType.NOT_FOUND),
  NICKNAME_ALREADY_EXISTS(ErrorType.CONFLICT);

  private final ErrorType type;
}
