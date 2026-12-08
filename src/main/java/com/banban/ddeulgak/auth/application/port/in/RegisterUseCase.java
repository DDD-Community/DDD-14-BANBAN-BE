package com.banban.ddeulgak.auth.application.port.in;

public interface RegisterUseCase {

  AuthTokenResult register(RegisterCommand command);
}
