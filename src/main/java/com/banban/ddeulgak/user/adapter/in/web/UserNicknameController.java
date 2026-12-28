package com.banban.ddeulgak.user.adapter.in.web;

import com.banban.ddeulgak.user.application.port.in.UserNicknameUseCase;
import io.swagger.v3.oas.annotations.Operation;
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
@RequestMapping("/api/v1/users/me/nickname")
@RequiredArgsConstructor
class UserNicknameController {

  private final UserNicknameUseCase nicknames;

  @GetMapping
  @Operation(summary = "내 닉네임 조회")
  Nickname get(@AuthenticationPrincipal Jwt jwt) {
    return new Nickname(nicknames.get(UUID.fromString(jwt.getSubject())));
  }

  @PatchMapping
  @Operation(summary = "내 닉네임 변경", description = "2~10자의 닉네임으로 변경합니다. 중복 닉네임은 409를 반환합니다.")
  Nickname update(@AuthenticationPrincipal Jwt jwt, @RequestBody Nickname request) {
    return new Nickname(nicknames.update(UUID.fromString(jwt.getSubject()), request.nickname()));
  }

  record Nickname(String nickname) {}
}
