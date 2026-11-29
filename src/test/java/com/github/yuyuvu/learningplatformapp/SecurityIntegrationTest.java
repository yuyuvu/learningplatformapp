package com.github.yuyuvu.learningplatformapp;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;

/** Проверки ограничений подписанного токена независимо от ролей в MockMvc. */
class SecurityIntegrationTest extends IntegrationSupport {
  @Autowired JwtEncoder encoder;
  @Autowired JwtDecoder decoder;

  /** Отклоняем токен, срок действия которого закончился. */
  @Test
  void expiredTokenIsRejected() {
    assertThatThrownBy(
            () ->
                decoder.decode(
                    token("learning-platform", "learning-api", Instant.now().minusSeconds(300))))
        .isInstanceOf(org.springframework.security.oauth2.jwt.JwtValidationException.class);
  }

  /** Проверяем издателя даже при правильной подписи токена. */
  @Test
  void foreignIssuerIsRejected() {
    assertThatThrownBy(
            () ->
                decoder.decode(
                    token("another-platform", "learning-api", Instant.now().plusSeconds(300))))
        .isInstanceOf(org.springframework.security.oauth2.jwt.JwtValidationException.class);
  }

  /** Отклоняем токен, предназначенный другому приложению. */
  @Test
  void foreignAudienceIsRejected() {
    assertThatThrownBy(
            () ->
                decoder.decode(
                    token("learning-platform", "another-api", Instant.now().plusSeconds(300))))
        .isInstanceOf(org.springframework.security.oauth2.jwt.JwtValidationException.class);
  }

  /** Подписываем тестовый токен с выбранными условиями проверки. */
  private String token(String issuer, String audience, Instant expiresAt) {
    var claims =
        JwtClaimsSet.builder()
            .issuer(issuer)
            .subject(student.getId().toString())
            .audience(List.of(audience))
            .issuedAt(Instant.now().minusSeconds(600))
            .expiresAt(expiresAt)
            .claim("role", "STUDENT")
            .build();
    return encoder
        .encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
        .getTokenValue();
  }
}
