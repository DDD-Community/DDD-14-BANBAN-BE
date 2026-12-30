package com.banban.ddeulgak.auth.adapter.in.web;

import com.banban.ddeulgak.auth.application.port.in.LoginUseCase;
import com.banban.ddeulgak.auth.application.port.in.LogoutUseCase;
import com.banban.ddeulgak.auth.application.port.in.RefreshTokenUseCase;
import com.banban.ddeulgak.auth.application.port.in.RegisterUseCase;
import com.banban.ddeulgak.auth.application.port.in.WithdrawUseCase;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
class AuthController implements AuthApi {

  private final LoginUseCase loginUseCase;
  private final RegisterUseCase registerUseCase;
  private final RefreshTokenUseCase refreshTokenUseCase;
  private final LogoutUseCase logoutUseCase;
  private final WithdrawUseCase withdrawUseCase;

  @PostMapping("/login")
  @Override
  public TokenResponse login(@Valid @RequestBody LoginRequest request) {
    return TokenResponse.from(loginUseCase.login(request.toCommand()));
  }

  @PostMapping("/register")
  @ResponseStatus(HttpStatus.CREATED)
  @Override
  public TokenResponse register(@Valid @RequestBody RegisterRequest request) {
    return TokenResponse.from(registerUseCase.register(request.toCommand()));
  }

  @PostMapping("/refresh")
  @Override
  public TokenResponse refresh(@Valid @RequestBody RefreshTokenRequest request) {
    return TokenResponse.from(refreshTokenUseCase.refresh(request.toCommand()));
  }

  @PostMapping("/logout")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @Override
  public void logout(@Valid @RequestBody LogoutRequest request) {
    logoutUseCase.logout(request.toCommand());
  }

  @PostMapping("/withdraw")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @Override
  public void withdraw(
      @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody WithdrawRequest request) {
    withdrawUseCase.withdraw(request.toCommand(UUID.fromString(jwt.getSubject())));
  }
}
