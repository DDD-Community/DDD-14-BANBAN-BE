package com.banban.ddeulgak.auth.application.port.in;

public record LoginCommand(String provider, String idToken) {}
