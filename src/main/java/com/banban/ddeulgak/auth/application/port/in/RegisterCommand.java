package com.banban.ddeulgak.auth.application.port.in;

public record RegisterCommand(String provider, String idToken, boolean pushEnabled) {}
