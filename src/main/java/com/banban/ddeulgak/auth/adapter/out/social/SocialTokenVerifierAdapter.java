package com.banban.ddeulgak.auth.adapter.out.social;

import com.banban.ddeulgak.auth.application.domain.InvalidSocialTokenException;
import com.banban.ddeulgak.auth.application.domain.SocialProvider;
import com.banban.ddeulgak.auth.application.port.out.SocialTokenVerifier;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;

@RequiredArgsConstructor
class SocialTokenVerifierAdapter implements SocialTokenVerifier {

  private final Map<SocialProvider, JwtDecoder> decoders;

  @Override
  public String verify(SocialProvider provider, String idToken) {
    try {
      return decoders.get(provider).decode(idToken).getSubject();
    } catch (JwtException e) {
      throw new InvalidSocialTokenException(provider, e);
    }
  }
}
