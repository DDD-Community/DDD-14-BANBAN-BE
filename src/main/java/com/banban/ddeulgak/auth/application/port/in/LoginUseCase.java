package com.banban.ddeulgak.auth.application.port.in;

public interface LoginUseCase {

  AuthTokenResult login(LoginCommand command);
}
