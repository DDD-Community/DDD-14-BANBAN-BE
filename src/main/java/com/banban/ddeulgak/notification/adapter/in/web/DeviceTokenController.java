package com.banban.ddeulgak.notification.adapter.in.web;

import com.banban.ddeulgak.notification.application.port.in.DeleteDeviceTokenCommand;
import com.banban.ddeulgak.notification.application.port.in.DeleteDeviceTokenUseCase;
import com.banban.ddeulgak.notification.application.port.in.RegisterDeviceTokenUseCase;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users/me/device-tokens")
@RequiredArgsConstructor
class DeviceTokenController implements DeviceTokenApi {

  private final RegisterDeviceTokenUseCase registerDeviceTokenUseCase;
  private final DeleteDeviceTokenUseCase deleteDeviceTokenUseCase;

  @PutMapping
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @Override
  public void register(
      @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody RegisterDeviceTokenRequest request) {
    registerDeviceTokenUseCase.register(request.toCommand(userId(jwt)));
  }

  @DeleteMapping
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @Override
  public void delete(@AuthenticationPrincipal Jwt jwt, @RequestParam String token) {
    deleteDeviceTokenUseCase.delete(new DeleteDeviceTokenCommand(userId(jwt), token));
  }

  private static UUID userId(Jwt jwt) {
    return UUID.fromString(jwt.getSubject());
  }
}
