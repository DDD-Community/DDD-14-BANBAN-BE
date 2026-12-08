package com.banban.ddeulgak;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.time.Instant;
import java.util.List;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.web.servlet.MockMvc;

@IntegrationTest
class SecurityTest {

  static final String PROTECTED_PATH = "/any-protected-path";
  static final String ISSUER = "ddeulgak";
  static final String AUDIENCE = "ddeulgak-api";

  @Autowired MockMvc mockMvc;
  @Autowired SecretKey jwtSecretKey;

  @Test
  void requestWithoutTokenIsUnauthorized() throws Exception {
    mockMvc.perform(get(PROTECTED_PATH)).andExpect(status().isUnauthorized());
  }

  @Test
  void requestWithValidTokenPassesAuthentication() throws Exception {
    String token = sign(jwtSecretKey, ISSUER, AUDIENCE, Instant.now().plusSeconds(60));

    mockMvc
        .perform(get(PROTECTED_PATH).header("Authorization", "Bearer " + token))
        .andExpect(status().isNotFound());
  }

  @Test
  void requestWithTokenSignedByOtherKeyIsUnauthorized() throws Exception {
    var otherKey = new SecretKeySpec(new byte[32], "HmacSHA256");
    String token = sign(otherKey, ISSUER, AUDIENCE, Instant.now().plusSeconds(60));

    mockMvc
        .perform(get(PROTECTED_PATH).header("Authorization", "Bearer " + token))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void requestWithExpiredTokenIsUnauthorized() throws Exception {
    String token = sign(jwtSecretKey, ISSUER, AUDIENCE, Instant.now().minusSeconds(120));

    mockMvc
        .perform(get(PROTECTED_PATH).header("Authorization", "Bearer " + token))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void requestWithTokenFromOtherIssuerIsUnauthorized() throws Exception {
    String token = sign(jwtSecretKey, "other-issuer", AUDIENCE, Instant.now().plusSeconds(60));

    mockMvc
        .perform(get(PROTECTED_PATH).header("Authorization", "Bearer " + token))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void requestWithTokenForOtherAudienceIsUnauthorized() throws Exception {
    String token = sign(jwtSecretKey, ISSUER, "other-audience", Instant.now().plusSeconds(60));

    mockMvc
        .perform(get(PROTECTED_PATH).header("Authorization", "Bearer " + token))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void apiDocsAreAccessibleWithoutAuthentication() throws Exception {
    mockMvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
  }

  private static String sign(SecretKey key, String issuer, String audience, Instant expiresAt) {
    var encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
    var claims =
        JwtClaimsSet.builder()
            .issuer(issuer)
            .audience(List.of(audience))
            .subject("1")
            .issuedAt(expiresAt.minusSeconds(600))
            .expiresAt(expiresAt)
            .build();
    return encoder
        .encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
        .getTokenValue();
  }
}
