package com.banban.ddeulgak.user.adapter.in.web;

import com.banban.ddeulgak.user.application.port.in.GetUserPreferenceUseCase;
import com.banban.ddeulgak.user.application.port.in.UpdateUserPreferenceUseCase;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users/me/preferences")
@RequiredArgsConstructor
class UserPreferenceController implements UserPreferenceApi {

  private final GetUserPreferenceUseCase getUserPreferenceUseCase;
  private final UpdateUserPreferenceUseCase updateUserPreferenceUseCase;

  @GetMapping
  @Override
  public UserPreferenceResponse get(@AuthenticationPrincipal Jwt jwt) {
    return UserPreferenceResponse.from(getUserPreferenceUseCase.get(userId(jwt)));
  }

  @PatchMapping
  @Override
  public UserPreferenceResponse update(
      @AuthenticationPrincipal Jwt jwt, @RequestBody UpdateUserPreferenceRequest request) {
    return UserPreferenceResponse.from(
        updateUserPreferenceUseCase.update(request.toCommand(userId(jwt))));
  }

  private static UUID userId(Jwt jwt) {
    return UUID.fromString(jwt.getSubject());
  }
}
