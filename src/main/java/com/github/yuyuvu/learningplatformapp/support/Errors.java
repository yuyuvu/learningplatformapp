package com.github.yuyuvu.learningplatformapp.support;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

/** Компонент для формирования одинаковых ошибок в контроллерах и проверках безопасности. */
@Component
@RequiredArgsConstructor
public class Errors {
  private final ObjectMapper mapper;

  /** Подготавливаем ответ с текущим временем и общим идентификатором запроса. */
  public ErrorDto body(
      HttpStatus status, String text, HttpServletRequest request, List<String> errors) {
    return new ErrorDto(
        status.value(),
        status.name(),
        text,
        request.getRequestURI(),
        Instant.now(),
        MDC.get("traceId"),
        errors);
  }

  /** Записываем ошибку напрямую, если запрос остановлен до вызова контроллера. */
  public void write(HttpServletRequest req, HttpServletResponse res, HttpStatus status, String text)
      throws java.io.IOException {
    res.setStatus(status.value());
    res.setContentType("application/json;charset=UTF-8");
    res.getWriter().write(mapper.writeValueAsString(body(status, text, req, List.of())));
  }
}
