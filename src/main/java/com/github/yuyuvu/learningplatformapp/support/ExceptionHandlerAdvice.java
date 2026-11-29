package com.github.yuyuvu.learningplatformapp.support;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/** Обработка ошибок API без передачи SQL и внутренних подробностей пользователю. */
@RestControllerAdvice
@RequiredArgsConstructor
@Slf4j
public class ExceptionHandlerAdvice {
  private final Errors errors;

  /** Возвращаем ожидаемую ошибку выполнения операции. */
  @ExceptionHandler(ApiException.class)
  ResponseEntity<ErrorDto> business(ApiException e, HttpServletRequest req) {
    return response(e.getStatus(), e.getMessage(), req, List.of());
  }

  /** Собираем сообщения о неверных полях запроса. */
  @ExceptionHandler(MethodArgumentNotValidException.class)
  ResponseEntity<ErrorDto> validation(MethodArgumentNotValidException e, HttpServletRequest req) {
    return response(
        HttpStatus.BAD_REQUEST,
        "Проверьте данные запроса",
        req,
        e.getBindingResult().getFieldErrors().stream()
            .map(x -> x.getField() + ": " + x.getDefaultMessage())
            .toList());
  }

  /** Сообщаем о некорректном JSON или параметре без раскрытия внутреннего исключения. */
  @ExceptionHandler({
    HttpMessageNotReadableException.class,
    MethodArgumentTypeMismatchException.class,
    jakarta.validation.ConstraintViolationException.class,
    org.springframework.web.method.annotation.HandlerMethodValidationException.class
  })
  ResponseEntity<ErrorDto> malformed(Exception e, HttpServletRequest req) {
    return response(
        HttpStatus.BAD_REQUEST, "Некорректный формат запроса или параметров", req, List.of());
  }

  /** Преобразуем отказ доступа в ответ с кодом 403. */
  @ExceptionHandler(AccessDeniedException.class)
  ResponseEntity<ErrorDto> denied(Exception e, HttpServletRequest req) {
    return response(
        HttpStatus.FORBIDDEN, "Недостаточно прав для выполнения операции", req, List.of());
  }

  /** Обрабатываем нарушение ограничения или одновременное изменение записи. */
  @ExceptionHandler({
    DataIntegrityViolationException.class,
    ObjectOptimisticLockingFailureException.class,
    CannotAcquireLockException.class
  })
  ResponseEntity<ErrorDto> conflict(Exception e, HttpServletRequest req) {
    return response(
        HttpStatus.CONFLICT,
        "Запись уже существует, связана с другими данными или была изменена другим запросом",
        req,
        List.of());
  }

  /** Сохраняем неожиданный сбой в журнале и возвращаем общее сообщение. */
  @ExceptionHandler(Exception.class)
  ResponseEntity<ErrorDto> unexpected(Exception e, HttpServletRequest req) {
    log.error("Ошибка выполнения запроса", e);
    return response(
        HttpStatus.INTERNAL_SERVER_ERROR, "Не удалось выполнить запрос", req, List.of());
  }

  /** Формируем ответ в общем формате ошибок приложения. */
  private ResponseEntity<ErrorDto> response(
      HttpStatus status, String text, HttpServletRequest req, List<String> details) {
    return ResponseEntity.status(status).body(errors.body(status, text, req, details));
  }

  /** Возвращаем 404 для отсутствующего маршрута. */
  @ExceptionHandler({
    org.springframework.web.servlet.resource.NoResourceFoundException.class,
    org.springframework.web.servlet.NoHandlerFoundException.class
  })
  ResponseEntity<ErrorDto> notFound(Exception e, HttpServletRequest req) {
    return response(HttpStatus.NOT_FOUND, "Запрошенный путь не найден", req, List.of());
  }

  /** Обрабатываем неподдерживаемый метод запроса. */
  @ExceptionHandler(org.springframework.web.HttpRequestMethodNotSupportedException.class)
  ResponseEntity<ErrorDto> wrongMethod(Exception e, HttpServletRequest req) {
    return response(
        HttpStatus.METHOD_NOT_ALLOWED, "Этот HTTP-метод не поддерживается", req, List.of());
  }

  /** Сообщаем, что тело запроса необходимо передать в поддерживаемом формате. */
  @ExceptionHandler(org.springframework.web.HttpMediaTypeNotSupportedException.class)
  ResponseEntity<ErrorDto> wrongMedia(Exception e, HttpServletRequest req) {
    return response(
        HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Неподдерживаемый формат тела запроса", req, List.of());
  }

  /** Проверяем наличие обязательных параметров запроса. */
  @ExceptionHandler(org.springframework.web.bind.MissingServletRequestParameterException.class)
  ResponseEntity<ErrorDto> missingParameter(Exception e, HttpServletRequest req) {
    return response(
        HttpStatus.BAD_REQUEST, "Не передан обязательный параметр запроса", req, List.of());
  }
}
