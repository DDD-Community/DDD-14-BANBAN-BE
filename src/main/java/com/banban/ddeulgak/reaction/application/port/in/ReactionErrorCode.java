package com.banban.ddeulgak.reaction.application.port.in;

import com.banban.ddeulgak.common.domain.exception.ErrorCode;
import com.banban.ddeulgak.common.domain.exception.ErrorType;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;

@Getter
@Accessors(fluent = true)
@RequiredArgsConstructor
public enum ReactionErrorCode implements ErrorCode {
  IDEA_NOT_FOUND(ErrorType.NOT_FOUND);

  private final ErrorType type;
}
