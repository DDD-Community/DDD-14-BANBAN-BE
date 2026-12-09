package com.banban.ddeulgak.auth.adapter.out.social;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.banban.ddeulgak.auth.application.domain.SocialProvider;
import com.banban.ddeulgak.auth.application.port.in.AuthErrorCode;
import com.banban.ddeulgak.common.domain.exception.BusinessException;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

class SocialTokenVerifierAdapterTest {

  static final String CLIENT_ID = "test-client-id";

  static RSAKey providerKey;
  static RSAKey otherKey;
  static SocialTokenVerifierAdapter verifier;

  @BeforeAll
  static void setUp() throws Exception {
    providerKey = new RSAKeyGenerator(2048).keyID("provider").generate();
    otherKey = new RSAKeyGenerator(2048).keyID("other").generate();

    NimbusJwtDecoder decoder = NimbusJwtDecoder.withPublicKey(providerKey.toRSAPublicKey()).build();
    decoder.setJwtValidator(
        IdTokenValidators.of(SocialTokenVerifierConfig.KAKAO_ISSUER, CLIENT_ID));
    verifier = new SocialTokenVerifierAdapter(Map.of(SocialProvider.KAKAO, decoder));
  }

  @Test
  void returnsSubjectOfValidToken() {
    String token = sign(providerKey, SocialTokenVerifierConfig.KAKAO_ISSUER, CLIENT_ID, future());

    assertThat(verifier.verify(SocialProvider.KAKAO, token)).isEqualTo("kakao-user-1");
  }

  @Test
  void rejectsTokenSignedByOtherKey() {
    String token = sign(otherKey, SocialTokenVerifierConfig.KAKAO_ISSUER, CLIENT_ID, future());

    assertThatThrownBy(() -> verifier.verify(SocialProvider.KAKAO, token))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode")
        .isEqualTo(AuthErrorCode.INVALID_SOCIAL_TOKEN);
  }

  @Test
  void rejectsTokenIssuedForOtherApp() {
    String token =
        sign(providerKey, SocialTokenVerifierConfig.KAKAO_ISSUER, "other-client-id", future());

    assertThatThrownBy(() -> verifier.verify(SocialProvider.KAKAO, token))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode")
        .isEqualTo(AuthErrorCode.INVALID_SOCIAL_TOKEN);
  }

  @Test
  void rejectsTokenFromOtherIssuer() {
    String token = sign(providerKey, SocialTokenVerifierConfig.APPLE_ISSUER, CLIENT_ID, future());

    assertThatThrownBy(() -> verifier.verify(SocialProvider.KAKAO, token))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode")
        .isEqualTo(AuthErrorCode.INVALID_SOCIAL_TOKEN);
  }

  @Test
  void rejectsExpiredToken() {
    String token =
        sign(
            providerKey,
            SocialTokenVerifierConfig.KAKAO_ISSUER,
            CLIENT_ID,
            Instant.now().minusSeconds(120));

    assertThatThrownBy(() -> verifier.verify(SocialProvider.KAKAO, token))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode")
        .isEqualTo(AuthErrorCode.INVALID_SOCIAL_TOKEN);
  }

  private static Instant future() {
    return Instant.now().plusSeconds(60);
  }

  private static String sign(RSAKey key, String issuer, String audience, Instant expiresAt) {
    var encoder = new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(key)));
    var claims =
        JwtClaimsSet.builder()
            .issuer(issuer)
            .audience(List.of(audience))
            .subject("kakao-user-1")
            .issuedAt(expiresAt.minusSeconds(600))
            .expiresAt(expiresAt)
            .build();
    return encoder
        .encode(JwtEncoderParameters.from(JwsHeader.with(SignatureAlgorithm.RS256).build(), claims))
        .getTokenValue();
  }
}
