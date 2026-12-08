package com.banban.ddeulgak;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.time.Instant;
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

  @Autowired MockMvc mockMvc;
  @Autowired SecretKey jwtSecretKey;

  @Test
  void requestWithoutTokenIsUnauthorized() throws Exception {
    mockMvc.perform(get(PROTECTED_PATH)).andExpect(status().isUnauthorized());
  }

  @Test
  void requestWithValidTokenPassesAuthentication() throws Exception {
    String token = sign(jwtSecretKey, Instant.now().plusSeconds(60));

    mockMvc
        .perform(get(PROTECTED_PATH).header("Authorization", "Bearer " + token))
        .andExpect(status().isNotFound());
  }

  @Test
  void requestWithTokenSignedByOtherKeyIsUnauthorized() throws Exception {
    var otherKey = new SecretKeySpec(new byte[32], "HmacSHA256");
    String token = sign(otherKey, Instant.now().plusSeconds(60));

    mockMvc
        .perform(get(PROTECTED_PATH).header("Authorization", "Bearer " + token))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void requestWithExpiredTokenIsUnauthorized() throws Exception {
    String token = sign(jwtSecretKey, Instant.now().minusSeconds(120));

    mockMvc
        .perform(get(PROTECTED_PATH).header("Authorization", "Bearer " + token))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void apiDocsAreAccessibleWithoutAuthentication() throws Exception {
    mockMvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
  }

  private static String sign(SecretKey key, Instant expiresAt) {
    var encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
    var claims =
        JwtClaimsSet.builder()
            .subject("1")
            .issuedAt(expiresAt.minusSeconds(600))
            .expiresAt(expiresAt)
            .build();
    return encoder
        .encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
        .getTokenValue();
  }
}
