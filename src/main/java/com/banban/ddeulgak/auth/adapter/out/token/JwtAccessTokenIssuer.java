package com.banban.ddeulgak.auth.adapter.out.token;

import com.banban.ddeulgak.auth.application.port.out.AccessTokenIssuer;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.time.Duration;
import java.time.Instant;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Component;

@Component
class JwtAccessTokenIssuer implements AccessTokenIssuer {

  private final JwtEncoder encoder;
  private final Duration accessTokenTtl;

  JwtAccessTokenIssuer(
      SecretKey jwtSecretKey, @Value("${jwt.access-token-ttl}") Duration accessTokenTtl) {
    this.encoder = new NimbusJwtEncoder(new ImmutableSecret<>(jwtSecretKey));
    this.accessTokenTtl = accessTokenTtl;
  }

  @Override
  public String issue(Long userId) {
    Instant now = Instant.now();
    JwtClaimsSet claims =
        JwtClaimsSet.builder()
            .subject(userId.toString())
            .issuedAt(now)
            .expiresAt(now.plus(accessTokenTtl))
            .build();
    return encoder
        .encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
        .getTokenValue();
  }
}
