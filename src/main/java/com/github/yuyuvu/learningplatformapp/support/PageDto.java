package com.github.yuyuvu.learningplatformapp.support;

import java.util.List;
import org.springframework.data.domain.Page;

/** Страница результатов с количеством записей и общим числом страниц. */
public record PageDto<T>(
    List<T> content, int number, int size, long totalElements, int totalPages) {
  /** Преобразуем страницу Spring в формат ответа API. */
  public static <T> PageDto<T> from(Page<T> page) {
    return new PageDto<>(
        page.getContent(),
        page.getNumber(),
        page.getSize(),
        page.getTotalElements(),
        page.getTotalPages());
  }
}
