package com.banban.ddeulgak.auth.application.port.out;

import com.banban.ddeulgak.auth.application.domain.SocialProvider;

public interface SocialTokenVerifier {

  String verify(SocialProvider provider, String idToken);
}
