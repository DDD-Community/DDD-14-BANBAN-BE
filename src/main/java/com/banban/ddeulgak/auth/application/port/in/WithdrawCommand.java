package com.banban.ddeulgak.auth.application.port.in;

import java.util.List;
import java.util.UUID;

public record WithdrawCommand(
    UUID userId, String authorizationCode, List<String> reasons, String detail) {}
