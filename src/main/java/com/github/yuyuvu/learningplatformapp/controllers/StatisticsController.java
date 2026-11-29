package com.github.yuyuvu.learningplatformapp.controllers;

import com.github.yuyuvu.learningplatformapp.services.StatisticsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Получение статистики обучения. */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Статистика обучения")
public class StatisticsController {
  private final StatisticsService service;

  /** Получить статистику курса. */
  @GetMapping("/courses/{id}/statistics")
  @Operation(summary = "Получить статистику курса")
  @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
  public Api.CourseStats course(@PathVariable @Positive(message = "Некорректный id") long id) {
    return service.course(id);
  }
}
