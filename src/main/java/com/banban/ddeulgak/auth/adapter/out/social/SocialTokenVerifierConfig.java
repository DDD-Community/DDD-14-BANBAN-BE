package com.banban.ddeulgak.auth.adapter.out.social;

import com.banban.ddeulgak.auth.application.domain.SocialProvider;
import com.banban.ddeulgak.auth.application.port.out.SocialTokenVerifier;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

@Configuration
class SocialTokenVerifierConfig {

  static final String KAKAO_ISSUER = "https://kauth.kakao.com";
  static final String KAKAO_JWK_SET_URI = "https://kauth.kakao.com/.well-known/jwks.json";
  static final String APPLE_ISSUER = "https://appleid.apple.com";
  static final String APPLE_JWK_SET_URI = "https://appleid.apple.com/auth/keys";

  @Bean
  SocialTokenVerifier socialTokenVerifier(
      @Value("${oauth.kakao.client-id}") String kakaoClientId,
      @Value("${oauth.apple.client-id}") String appleClientId) {
    return new SocialTokenVerifierAdapter(
        Map.of(
            SocialProvider.KAKAO, decoder(KAKAO_JWK_SET_URI, KAKAO_ISSUER, kakaoClientId),
            SocialProvider.APPLE, decoder(APPLE_JWK_SET_URI, APPLE_ISSUER, appleClientId)));
  }

  private static JwtDecoder decoder(String jwkSetUri, String issuer, String clientId) {
    NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(jwkSetUri).build();
    decoder.setJwtValidator(IdTokenValidators.of(issuer, clientId));
    return decoder;
  }
}
