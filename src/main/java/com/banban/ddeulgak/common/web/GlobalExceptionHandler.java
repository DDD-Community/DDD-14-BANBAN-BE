package com.banban.ddeulgak.common.web;

import com.banban.ddeulgak.common.domain.exception.BusinessException;
import com.banban.ddeulgak.common.domain.exception.ErrorType;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

  private static final String CODE = "code";

  @ExceptionHandler(BusinessException.class)
  ProblemDetail handleBusiness(BusinessException e) {
    ProblemDetail problem =
        ProblemDetail.forStatusAndDetail(toStatus(e.getErrorCode().type()), e.getMessage());
    problem.setProperty(CODE, e.getErrorCode().name());
    return problem;
  }

  @ExceptionHandler(IllegalArgumentException.class)
  ProblemDetail handleIllegalArgument(IllegalArgumentException e) {
    ProblemDetail problem =
        ProblemDetail.forStatusAndDetail(toStatus(ErrorType.INVALID_INPUT), e.getMessage());
    problem.setProperty(CODE, ErrorType.INVALID_INPUT.name());
    return problem;
  }

  @Override
  protected ResponseEntity<Object> handleExceptionInternal(
      Exception ex,
      Object body,
      HttpHeaders headers,
      HttpStatusCode statusCode,
      WebRequest request) {
    ResponseEntity<Object> response =
        super.handleExceptionInternal(ex, body, headers, statusCode, request);
    if (statusCode.value() == HttpStatus.BAD_REQUEST.value()
        && response != null
        && response.getBody() instanceof ProblemDetail problem) {
      problem.setProperty(CODE, ErrorType.INVALID_INPUT.name());
    }
    return response;
  }

  private static HttpStatus toStatus(ErrorType type) {
    return switch (type) {
      case INVALID_INPUT -> HttpStatus.BAD_REQUEST;
      case UNAUTHORIZED -> HttpStatus.UNAUTHORIZED;
      case NOT_FOUND -> HttpStatus.NOT_FOUND;
      case CONFLICT -> HttpStatus.CONFLICT;
    };
  }
}
