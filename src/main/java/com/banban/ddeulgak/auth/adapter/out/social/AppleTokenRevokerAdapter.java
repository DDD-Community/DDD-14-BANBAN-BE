package com.banban.ddeulgak.auth.adapter.out.social;

import com.banban.ddeulgak.auth.application.port.in.AuthErrorCode;
import com.banban.ddeulgak.auth.application.port.out.AppleTokenRevoker;
import com.banban.ddeulgak.common.domain.exception.BusinessException;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.ECDSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.interfaces.ECPrivateKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.text.ParseException;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

@Component
@ConditionalOnProperty(name = "oauth.apple.revoke-enabled", havingValue = "true")
class AppleTokenRevokerAdapter implements AppleTokenRevoker {

  private final RestClient restClient;
  private final String clientId;
  private final String teamId;
  private final String keyId;
  private final ECPrivateKey privateKey;

  AppleTokenRevokerAdapter(
      RestClient.Builder restClientBuilder,
      @Value("${oauth.apple.client-id}") String clientId,
      @Value("${oauth.apple.team-id}") String teamId,
      @Value("${oauth.apple.key-id}") String keyId,
      @Value("${oauth.apple.private-key}") String privateKey)
      throws GeneralSecurityException {
    this.restClient = restClientBuilder.baseUrl(SocialTokenVerifierConfig.APPLE_ISSUER).build();
    this.clientId = clientId;
    this.teamId = teamId;
    this.keyId = keyId;
    this.privateKey =
        (ECPrivateKey)
            KeyFactory.getInstance("EC")
                .generatePrivate(
                    new PKCS8EncodedKeySpec(
                        Base64.getMimeDecoder()
                            .decode(privateKey.replaceAll("-----[A-Z ]+-----|\\\\n", ""))));
  }

  @Override
  public void revoke(String authorizationCode, String providerUserId) {
    try {
      Map<String, Object> tokens =
          restClient
              .post()
              .uri("/auth/token")
              .contentType(MediaType.APPLICATION_FORM_URLENCODED)
              .body(form(Map.of("grant_type", "authorization_code", "code", authorizationCode)))
              .retrieve()
              .body(new ParameterizedTypeReference<>() {});
      String subject =
          SignedJWT.parse((String) tokens.get("id_token")).getJWTClaimsSet().getSubject();
      if (!providerUserId.equals(subject)) {
        throw new BusinessException(
            AuthErrorCode.INVALID_SOCIAL_TOKEN,
            "Apple authorization code belongs to another account");
      }
      restClient
          .post()
          .uri("/auth/revoke")
          .contentType(MediaType.APPLICATION_FORM_URLENCODED)
          .body(
              form(
                  Map.of(
                      "token",
                      (String) tokens.get("refresh_token"),
                      "token_type_hint",
                      "refresh_token")))
          .retrieve()
          .toBodilessEntity();
    } catch (HttpClientErrorException | ParseException e) {
      throw new BusinessException(
          AuthErrorCode.INVALID_SOCIAL_TOKEN, "Invalid Apple authorization code", e);
    }
  }

  private MultiValueMap<String, String> form(Map<String, String> parameters) {
    MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
    form.add("client_id", clientId);
    form.add("client_secret", clientSecret());
    parameters.forEach(form::add);
    return form;
  }

  private String clientSecret() {
    Instant now = Instant.now();
    SignedJWT jwt =
        new SignedJWT(
            new JWSHeader.Builder(JWSAlgorithm.ES256).keyID(keyId).build(),
            new JWTClaimsSet.Builder()
                .issuer(teamId)
                .subject(clientId)
                .audience(SocialTokenVerifierConfig.APPLE_ISSUER)
                .issueTime(Date.from(now))
                .expirationTime(Date.from(now.plus(Duration.ofMinutes(5))))
                .build());
    try {
      jwt.sign(new ECDSASigner(privateKey));
    } catch (JOSEException e) {
      throw new IllegalStateException("Could not sign Apple client secret", e);
    }
    return jwt.serialize();
  }
}
