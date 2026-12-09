package com.banban.ddeulgak.auth.application.port.in;

public interface RefreshTokenUseCase {

  AuthTokenResult refresh(RefreshTokenCommand command);
}
