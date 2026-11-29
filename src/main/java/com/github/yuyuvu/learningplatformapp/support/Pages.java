package com.github.yuyuvu.learningplatformapp.support;

import java.util.Set;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

/** Проверяем параметры страниц и ограничиваем допустимые поля сортировки. */
public final class Pages {
  /** Вспомогательные методы вызываются без создания объекта. */
  private Pages() {}

  /** Создаём страницу с ограничением размера и явным списком полей сортировки. */
  public static PageRequest of(
      int page, int size, String sort, String direction, String... allowed) {
    if (page < 0 || size < 1 || size > 100)
      throw ApiException.invalid("Номер страницы должен быть неотрицательным, размер от 1 до 100");
    if (!Set.of(allowed).contains(sort)) throw ApiException.invalid("Недопустимое поле сортировки");
    if (!direction.equalsIgnoreCase("asc") && !direction.equalsIgnoreCase("desc"))
      throw ApiException.invalid("Направление сортировки должно быть asc или desc");
    var order = Sort.by(Sort.Direction.fromString(direction), sort);
    if (!sort.equals("id")) order = order.and(Sort.by("id"));
    return PageRequest.of(page, size, order);
  }
}
