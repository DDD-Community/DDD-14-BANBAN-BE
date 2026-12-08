package com.banban.ddeulgak.auth.adapter.out.social;

import com.banban.ddeulgak.auth.application.domain.SocialProvider;
import com.banban.ddeulgak.auth.application.port.in.AuthErrorCode;
import com.banban.ddeulgak.auth.application.port.out.SocialTokenVerifier;
import com.banban.ddeulgak.common.domain.exception.BusinessException;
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
      throw new BusinessException(
          AuthErrorCode.INVALID_SOCIAL_TOKEN, "Invalid " + provider + " id_token", e);
    }
  }
}
