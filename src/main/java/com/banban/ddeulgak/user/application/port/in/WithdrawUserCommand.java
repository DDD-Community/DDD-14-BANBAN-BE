package com.banban.ddeulgak.user.application.port.in;

import java.util.List;
import java.util.UUID;

public record WithdrawUserCommand(UUID userId, List<String> reasons, String detail) {}
