package com.banban.ddeulgak.auth.adapter.out.social;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withBadRequest;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.banban.ddeulgak.auth.application.port.in.AuthErrorCode;
import com.banban.ddeulgak.common.domain.exception.BusinessException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.ECDSASigner;
import com.nimbusds.jose.crypto.ECDSAVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.ECPrivateKey;
import java.security.interfaces.ECPublicKey;
import java.security.spec.ECGenParameterSpec;
import java.util.Base64;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class AppleTokenRevokerAdapterTest {

  KeyPair keyPair;
  MockRestServiceServer server;
  AppleTokenRevokerAdapter adapter;

  @BeforeEach
  void setUp() throws Exception {
    KeyPairGenerator generator = KeyPairGenerator.getInstance("EC");
    generator.initialize(new ECGenParameterSpec("secp256r1"));
    keyPair = generator.generateKeyPair();
    String pem =
        "-----BEGIN PRIVATE KEY-----\n"
            + Base64.getMimeEncoder().encodeToString(keyPair.getPrivate().getEncoded())
            + "\n-----END PRIVATE KEY-----";
    RestClient.Builder builder = RestClient.builder();
    server = MockRestServiceServer.bindTo(builder).build();
    adapter = new AppleTokenRevokerAdapter(builder, "com.ddd.banban", "TEAM", "KEY", pem);
  }

  @Test
  void exchangesCodeAndRevokesRefreshToken() throws Exception {
    server
        .expect(requestTo("https://appleid.apple.com/auth/token"))
        .andExpect(content().formDataContains(Map.of("code", "code")))
        .andExpect(request -> verifyClientSecret((MockClientHttpRequest) request))
        .andRespond(
            withSuccess(
                """
                {"id_token": "%s", "refresh_token": "refresh"}
                """
                    .formatted(idToken("apple-user")),
                MediaType.APPLICATION_JSON));
    server
        .expect(requestTo("https://appleid.apple.com/auth/revoke"))
        .andExpect(
            content()
                .formDataContains(Map.of("token", "refresh", "token_type_hint", "refresh_token")))
        .andRespond(withSuccess());

    adapter.revoke("code", "apple-user");

    server.verify();
  }

  @Test
  void rejectsCodeOfAnotherAccount() throws Exception {
    server
        .expect(requestTo("https://appleid.apple.com/auth/token"))
        .andRespond(
            withSuccess(
                """
                {"id_token": "%s", "refresh_token": "refresh"}
                """
                    .formatted(idToken("someone-else")),
                MediaType.APPLICATION_JSON));

    assertThatThrownBy(() -> adapter.revoke("code", "apple-user"))
        .isInstanceOfSatisfying(
            BusinessException.class,
            e -> assertThat(e.getErrorCode()).isEqualTo(AuthErrorCode.INVALID_SOCIAL_TOKEN));
    server.verify();
  }

  @Test
  void rejectsInvalidCode() {
    server.expect(requestTo("https://appleid.apple.com/auth/token")).andRespond(withBadRequest());

    assertThatThrownBy(() -> adapter.revoke("code", "apple-user"))
        .isInstanceOfSatisfying(
            BusinessException.class,
            e -> assertThat(e.getErrorCode()).isEqualTo(AuthErrorCode.INVALID_SOCIAL_TOKEN));
  }

  private void verifyClientSecret(MockClientHttpRequest request) {
    String secret =
        URLDecoder.decode(
            request.getBodyAsString().replaceAll(".*client_secret=([^&]+).*", "$1"),
            StandardCharsets.UTF_8);
    try {
      SignedJWT jwt = SignedJWT.parse(secret);
      assertThat(jwt.verify(new ECDSAVerifier((ECPublicKey) keyPair.getPublic()))).isTrue();
      assertThat(jwt.getHeader().getKeyID()).isEqualTo("KEY");
      assertThat(jwt.getJWTClaimsSet().getIssuer()).isEqualTo("TEAM");
      assertThat(jwt.getJWTClaimsSet().getSubject()).isEqualTo("com.ddd.banban");
    } catch (Exception e) {
      throw new AssertionError(e);
    }
  }

  private String idToken(String subject) throws Exception {
    SignedJWT jwt =
        new SignedJWT(
            new JWSHeader(JWSAlgorithm.ES256), new JWTClaimsSet.Builder().subject(subject).build());
    jwt.sign(new ECDSASigner((ECPrivateKey) keyPair.getPrivate()));
    return jwt.serialize();
  }
}
