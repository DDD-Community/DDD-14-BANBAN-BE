package com.banban.ddeulgak.auth.adapter.out.token;

import com.banban.ddeulgak.auth.application.port.out.AccessTokenIssuer;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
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
  private final String issuer;
  private final String audience;
  private final Duration accessTokenTtl;

  JwtAccessTokenIssuer(
      SecretKey jwtSecretKey,
      @Value("${jwt.issuer}") String issuer,
      @Value("${jwt.audience}") String audience,
      @Value("${jwt.access-token-ttl}") Duration accessTokenTtl) {
    this.encoder = new NimbusJwtEncoder(new ImmutableSecret<>(jwtSecretKey));
    this.issuer = issuer;
    this.audience = audience;
    this.accessTokenTtl = accessTokenTtl;
  }

  @Override
  public String issue(Long userId) {
    Instant now = Instant.now();
    JwtClaimsSet claims =
        JwtClaimsSet.builder()
            .issuer(issuer)
            .audience(List.of(audience))
            .subject(userId.toString())
            .issuedAt(now)
            .expiresAt(now.plus(accessTokenTtl))
            .build();
    return encoder
        .encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
        .getTokenValue();
  }
}
