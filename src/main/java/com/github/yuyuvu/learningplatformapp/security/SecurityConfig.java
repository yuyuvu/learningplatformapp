package com.github.yuyuvu.learningplatformapp.security;

import com.github.yuyuvu.learningplatformapp.support.Errors;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

/** Настройки проверки JWT и доступа к запросам приложения. */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {
  /** Используем время UTC при проверке сроков и сохранении событий. */
  @Bean
  Clock clock() {
    return Clock.systemUTC();
  }

  /** Сохраняем пароли в виде хеша BCrypt. */
  @Bean
  PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder(12);
  }

  /** Получаем ключ подписи из конфигурации и проверяем его длину. */
  @Bean
  SecretKeySpec jwtKey(@Value("${app.security.secret}") String secret) {
    byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
    if (bytes.length < 32)
      throw new IllegalStateException("Ключ JWT должен содержать не менее 32 байт");
    return new SecretKeySpec(bytes, "HmacSHA256");
  }

  /** Подготавливаем компонент для подписи токенов приложения. */
  @Bean
  JwtEncoder jwtEncoder(SecretKeySpec key) {
    return new NimbusJwtEncoder(new ImmutableSecret<>(key));
  }

  /** Проверяем подпись, срок действия, издателя и назначение токена. */
  @Bean
  JwtDecoder jwtDecoder(SecretKeySpec key) {
    var decoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
    decoder.setJwtValidator(
        new DelegatingOAuth2TokenValidator<>(
            JwtValidators.createDefaultWithIssuer("learning-platform"),
            jwt ->
                jwt.getAudience().contains("learning-api")
                    ? OAuth2TokenValidatorResult.success()
                    : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token"))));
    return decoder;
  }

  /**
   * Оставляем открытыми вход, регистрацию, документацию и проверку готовности. Остальные запросы
   * требуют токен.
   */
  @Bean
  SecurityFilterChain security(HttpSecurity http, Errors errors) throws Exception {
    var roles = new JwtGrantedAuthoritiesConverter();
    roles.setAuthoritiesClaimName("role");
    roles.setAuthorityPrefix("ROLE_");
    var converter = new JwtAuthenticationConverter();
    converter.setJwtGrantedAuthoritiesConverter(roles);
    return http.csrf(c -> c.disable())
        .cors(c -> {})
        .sessionManagement(c -> c.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .authorizeHttpRequests(
            c ->
                c.requestMatchers(
                        "/api/auth/**",
                        "/swagger-ui/**",
                        "/swagger-ui.html",
                        "/v3/api-docs/**",
                        "/actuator/health/**",
                        "/actuator/health")
                    .permitAll()
                    .anyRequest()
                    .authenticated())
        .oauth2ResourceServer(
            c ->
                c.jwt(j -> j.jwtAuthenticationConverter(converter))
                    .authenticationEntryPoint(
                        (req, res, e) ->
                            errors.write(
                                req,
                                res,
                                HttpStatus.UNAUTHORIZED,
                                "Для доступа необходим действующий токен")))
        .exceptionHandling(
            c ->
                c.authenticationEntryPoint(
                        (req, res, e) ->
                            errors.write(
                                req,
                                res,
                                HttpStatus.UNAUTHORIZED,
                                "Для доступа необходим действующий токен"))
                    .accessDeniedHandler(
                        (req, res, e) ->
                            errors.write(
                                req,
                                res,
                                HttpStatus.FORBIDDEN,
                                "Недостаточно прав для выполнения операции")))
        .build();
  }
}
