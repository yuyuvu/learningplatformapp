package com.github.yuyuvu.learningplatformapp.support;

import java.time.Instant;
import java.util.List;

/** Единый ответ об ошибке с идентификатором запроса и пояснениями проверки данных. */
public record ErrorDto(
    int status,
    String code,
    String detail,
    String instance,
    Instant timestamp,
    String traceId,
    List<String> errors) {}
