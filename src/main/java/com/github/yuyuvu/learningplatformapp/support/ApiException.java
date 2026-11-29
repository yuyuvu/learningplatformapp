package com.github.yuyuvu.learningplatformapp.support;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/** Ошибка в бизнес-логике учебной платформы с HTTP-статусом и сообщением для пользователя. */
@Getter
public class ApiException extends RuntimeException {
  private final HttpStatus status;

  /** Создаём ошибку с сообщением, которое попадёт в ответ API. */
  public ApiException(HttpStatus status, String message) {
    super(message);
    this.status = status;
  }

  /** Сообщаем, что запрошенный объект не найден. */
  public static ApiException missing() {
    return new ApiException(HttpStatus.NOT_FOUND, "Запись не найдена");
  }

  /** Сообщаем, что данные запроса не подходят для операции. */
  public static ApiException invalid(String text) {
    return new ApiException(HttpStatus.BAD_REQUEST, text);
  }

  /** Сообщаем, что операция противоречит текущему состоянию данных. */
  public static ApiException conflict(String text) {
    return new ApiException(HttpStatus.CONFLICT, text);
  }
}
