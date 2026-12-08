package com.banban.ddeulgak.auth.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

import com.banban.ddeulgak.IntegrationTest;
import com.banban.ddeulgak.auth.application.domain.SocialProvider;
import com.banban.ddeulgak.auth.application.port.in.AuthErrorCode;
import com.banban.ddeulgak.auth.application.port.in.LoginCommand;
import com.banban.ddeulgak.auth.application.port.in.LoginUseCase;
import com.banban.ddeulgak.auth.application.port.in.RegisterCommand;
import com.banban.ddeulgak.auth.application.port.in.RegisterUseCase;
import com.banban.ddeulgak.auth.application.port.out.SocialTokenVerifier;
import com.banban.ddeulgak.common.domain.exception.BusinessException;
import java.time.LocalTime;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@IntegrationTest
class AuthServiceTest {

  @Autowired LoginUseCase loginUseCase;
  @Autowired RegisterUseCase registerUseCase;
  @Autowired JwtDecoder jwtDecoder;
  @MockitoBean SocialTokenVerifier socialTokenVerifier;

  String idToken;

  @BeforeEach
  void setUp() {
    idToken = UUID.randomUUID().toString();
    given(socialTokenVerifier.verify(SocialProvider.KAKAO, idToken)).willReturn("kakao-" + idToken);
  }

  @Test
  void loginAfterRegisterIssuesTokenForSameUser() {
    var registered = registerUseCase.register(registerCommand());
    var loggedIn = loginUseCase.login(new LoginCommand("KAKAO", idToken));

    assertThat(jwtDecoder.decode(loggedIn.accessToken()).getSubject())
        .isEqualTo(jwtDecoder.decode(registered.accessToken()).getSubject());
  }

  @Test
  void loginWithoutRegisterIsRejected() {
    assertThatThrownBy(() -> loginUseCase.login(new LoginCommand("KAKAO", idToken)))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode")
        .isEqualTo(AuthErrorCode.USER_NOT_REGISTERED);
  }

  @Test
  void registerTwiceIsRejected() {
    registerUseCase.register(registerCommand());

    assertThatThrownBy(() -> registerUseCase.register(registerCommand()))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode")
        .isEqualTo(AuthErrorCode.ALREADY_REGISTERED);
  }

  private RegisterCommand registerCommand() {
    return new RegisterCommand("KAKAO", idToken, "DEV_AI", "PRACTICAL_TOOL", LocalTime.of(9, 0));
  }
}
