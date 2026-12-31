package com.banban.ddeulgak.user.application.service;

import com.banban.ddeulgak.common.domain.exception.BusinessException;
import com.banban.ddeulgak.user.application.domain.User;
import com.banban.ddeulgak.user.application.port.in.UserErrorCode;
import com.banban.ddeulgak.user.application.port.in.UserNicknameUseCase;
import com.banban.ddeulgak.user.application.port.out.UserRepository;
import java.text.Normalizer;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class UserNicknameService implements UserNicknameUseCase {

  private final UserRepository users;

  @Override
  @Transactional(readOnly = true)
  public String get(UUID userId) {
    return users.findById(userId).map(User::nickname).orElseThrow(UserNicknameService::notFound);
  }

  @Override
  @Transactional
  public String update(UUID userId, String nickname) {
    if (nickname == null) {
      throw new IllegalArgumentException("Nickname is required");
    }
    String normalized = Normalizer.normalize(nickname.strip(), Normalizer.Form.NFC);
    int length = normalized.codePointCount(0, normalized.length());
    if (length < 2 || length > 10 || normalized.codePoints().anyMatch(Character::isISOControl)) {
      throw new IllegalArgumentException(
          "Nickname must contain 2 to 10 characters without control characters");
    }
    if (!users.updateNickname(userId, normalized)) {
      throw notFound();
    }
    return normalized;
  }

  private static BusinessException notFound() {
    return new BusinessException(UserErrorCode.USER_NOT_FOUND, "User not found");
  }
}
