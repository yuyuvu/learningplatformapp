package com.github.yuyuvu.learningplatformapp.support;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** Связываем обработку запроса и события в журнале одним идентификатором. */
@Component
@Order(-110)
@Slf4j
public class CorrelationFilter extends OncePerRequestFilter {
  /** Проверяем полученный идентификатор или создаём новый и очищаем контекст после ответа. */
  @Override
  protected void doFilterInternal(
      HttpServletRequest req, HttpServletResponse res, FilterChain chain)
      throws ServletException, IOException {
    var old = MDC.getCopyOfContextMap();
    String trace = req.getHeader("X-Request-Id");
    if (trace == null || !trace.matches("[a-zA-Z0-9_-]{1,80}"))
      trace = UUID.randomUUID().toString();
    MDC.put("traceId", trace);
    res.setHeader("X-Request-Id", trace);
    try {
      chain.doFilter(req, res);
      log.atInfo()
          .addKeyValue("method", req.getMethod())
          .addKeyValue("path", req.getRequestURI())
          .addKeyValue("status", res.getStatus())
          .log("Запрос обработан");
    } finally {
      MDC.clear();
      if (old != null) MDC.setContextMap(old);
    }
  }
}
