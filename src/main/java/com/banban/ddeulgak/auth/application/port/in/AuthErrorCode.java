package com.banban.ddeulgak.auth.application.port.in;

import com.banban.ddeulgak.common.domain.exception.ErrorCode;
import com.banban.ddeulgak.common.domain.exception.ErrorType;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;

@Getter
@Accessors(fluent = true)
@RequiredArgsConstructor
public enum AuthErrorCode implements ErrorCode {
  INVALID_SOCIAL_TOKEN(ErrorType.UNAUTHORIZED),
  USER_NOT_REGISTERED(ErrorType.NOT_FOUND),
  ALREADY_REGISTERED(ErrorType.CONFLICT),
  INVALID_REFRESH_TOKEN(ErrorType.UNAUTHORIZED),
  AUTHORIZATION_CODE_REQUIRED(ErrorType.INVALID_INPUT);

  private final ErrorType type;
}
