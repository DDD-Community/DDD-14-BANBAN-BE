package com.banban.ddeulgak.user.application.port.in;

import java.util.UUID;

public interface UserNicknameUseCase {

  String get(UUID userId);

  String update(UUID userId, String nickname);
}
