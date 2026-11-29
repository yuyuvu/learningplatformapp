package com.github.yuyuvu.learningplatformapp.security;

import com.github.yuyuvu.learningplatformapp.controllers.Api;
import com.github.yuyuvu.learningplatformapp.entities.User;
import java.time.Clock;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

/** Создаём токен для входа студента, преподавателя или администратора. */
@Component
@RequiredArgsConstructor
public class TokenService {
  private final JwtEncoder encoder;
  private final Clock clock;

  /** Выдаём токен на один час с идентификатором пользователя и его ролью. */
  public Api.Token issue(User user) {
    var now = clock.instant();
    var claims =
        JwtClaimsSet.builder()
            .issuer("learning-platform")
            .subject(user.getId().toString())
            .audience(List.of("learning-api"))
            .issuedAt(now)
            .expiresAt(now.plusSeconds(3600))
            .claim("role", user.getRole())
            .build();
    return new Api.Token(
        encoder
            .encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
            .getTokenValue(),
        "Bearer",
        3600);
  }
}
