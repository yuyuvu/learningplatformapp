package com.github.yuyuvu.learningplatformapp.controllers;

import com.github.yuyuvu.learningplatformapp.services.ContentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Запросы для просмотра и изменения расписания занятий. */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Расписание занятий")
public class ScheduleController {
  private final ContentService service;

  /** Получить расписание за период. */
  @GetMapping("/courses/{id}/schedule")
  @Operation(summary = "Получить расписание за период")
  @PreAuthorize("hasAnyRole('STUDENT','TEACHER','ADMIN')")
  public List<Api.ScheduleView> schedules(
      @PathVariable @Positive(message = "Некорректный id") long id,
      @RequestParam Instant start,
      @RequestParam Instant end) {
    return service.schedules(id, start, end);
  }

  /** Получить занятие из расписания. */
  @GetMapping("/schedules/{id}")
  @Operation(summary = "Получить занятие из расписания")
  @PreAuthorize("hasAnyRole('STUDENT','TEACHER','ADMIN')")
  public Api.ScheduleView schedule(@PathVariable @Positive(message = "Некорректный id") long id) {
    return service.schedule(id);
  }

  /** Добавить занятие в расписание. */
  @PostMapping("/lessons/{id}/schedules")
  @Operation(summary = "Добавить занятие в расписание")
  @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
  @ResponseStatus(HttpStatus.CREATED)
  public Api.ScheduleView createSchedule(
      @PathVariable @Positive(message = "Некорректный id") long id,
      @RequestBody @Valid Api.ScheduleInput input) {
    return service.saveSchedule(id, null, input);
  }

  /** Изменить занятие в расписании. */
  @PutMapping("/lessons/{lessonId}/schedules/{id}")
  @Operation(summary = "Изменить занятие в расписании")
  @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
  public Api.ScheduleView updateSchedule(
      @PathVariable long lessonId,
      @PathVariable @Positive(message = "Некорректный id") long id,
      @RequestBody @Valid Api.ScheduleInput input) {
    return service.saveSchedule(lessonId, id, input);
  }

  /** Удалить занятие из расписания. */
  @DeleteMapping("/schedules/{id}")
  @Operation(summary = "Удалить занятие из расписания")
  @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void deleteSchedule(@PathVariable @Positive(message = "Некорректный id") long id) {
    service.deleteSchedule(id);
  }
}
