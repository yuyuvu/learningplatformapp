package com.github.yuyuvu.learningplatformapp.controllers;

import com.github.yuyuvu.learningplatformapp.services.ContentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Запросы для работы с модулями, уроками и дополнительными материалами. */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Учебные материалы")
public class ContentController {
  private final ContentService service;

  /** Получить модули курса. */
  @GetMapping("/courses/{id}/modules")
  @Operation(summary = "Получить модули курса")
  @PreAuthorize("hasAnyRole('STUDENT','TEACHER','ADMIN')")
  public List<Api.ModuleView> modules(
      @PathVariable @Positive(message = "Некорректный id") long id) {
    return service.modules(id);
  }

  /** Получить модуль. */
  @GetMapping("/modules/{id}")
  @Operation(summary = "Получить модуль")
  @PreAuthorize("hasAnyRole('STUDENT','TEACHER','ADMIN')")
  public Api.ModuleView module(@PathVariable @Positive(message = "Некорректный id") long id) {
    return service.module(id);
  }

  /** Добавить модуль. */
  @PostMapping("/courses/{id}/modules")
  @Operation(summary = "Добавить модуль")
  @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
  @ResponseStatus(HttpStatus.CREATED)
  public Api.ModuleView createModule(
      @PathVariable @Positive(message = "Некорректный id") long id,
      @RequestBody @Valid Api.ModuleInput input) {
    return service.saveModule(id, null, input);
  }

  /** Изменить модуль. */
  @PutMapping("/courses/{courseId}/modules/{id}")
  @Operation(summary = "Изменить модуль")
  @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
  public Api.ModuleView updateModule(
      @PathVariable long courseId,
      @PathVariable @Positive(message = "Некорректный id") long id,
      @RequestBody @Valid Api.ModuleInput input) {
    return service.saveModule(courseId, id, input);
  }

  /** Удалить модуль курса без студентов. */
  @DeleteMapping("/modules/{id}")
  @Operation(summary = "Удалить модуль курса без студентов")
  @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void deleteModule(@PathVariable @Positive(message = "Некорректный id") long id) {
    service.deleteModule(id);
  }

  /** Получить уроки модуля. */
  @GetMapping("/modules/{id}/lessons")
  @Operation(summary = "Получить уроки модуля")
  @PreAuthorize("hasAnyRole('STUDENT','TEACHER','ADMIN')")
  public List<Api.LessonView> lessons(
      @PathVariable @Positive(message = "Некорректный id") long id) {
    return service.lessons(id);
  }

  /** Получить урок. */
  @GetMapping("/lessons/{id}")
  @Operation(summary = "Получить урок")
  @PreAuthorize("hasAnyRole('STUDENT','TEACHER','ADMIN')")
  public Api.LessonView lesson(@PathVariable @Positive(message = "Некорректный id") long id) {
    return service.lesson(id);
  }

  /** Добавить урок. */
  @PostMapping("/modules/{id}/lessons")
  @Operation(summary = "Добавить урок")
  @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
  @ResponseStatus(HttpStatus.CREATED)
  public Api.LessonView createLesson(
      @PathVariable @Positive(message = "Некорректный id") long id,
      @RequestBody @Valid Api.LessonInput input) {
    return service.saveLesson(id, null, input);
  }

  /** Изменить урок. */
  @PutMapping("/modules/{moduleId}/lessons/{id}")
  @Operation(summary = "Изменить урок")
  @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
  public Api.LessonView updateLesson(
      @PathVariable long moduleId,
      @PathVariable @Positive(message = "Некорректный id") long id,
      @RequestBody @Valid Api.LessonInput input) {
    return service.saveLesson(moduleId, id, input);
  }

  /** Удалить урок курса без студентов. */
  @DeleteMapping("/lessons/{id}")
  @Operation(summary = "Удалить урок курса без студентов")
  @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void deleteLesson(@PathVariable @Positive(message = "Некорректный id") long id) {
    service.deleteLesson(id);
  }

  /** Получить дополнительные материалы урока. */
  @GetMapping("/lessons/{id}/materials")
  @Operation(summary = "Получить дополнительные материалы урока")
  @PreAuthorize("hasAnyRole('STUDENT','TEACHER','ADMIN')")
  public List<Api.MaterialView> materials(
      @PathVariable @Positive(message = "Некорректный id") long id) {
    return service.materials(id);
  }

  /** Получить дополнительный материал. */
  @GetMapping("/materials/{id}")
  @Operation(summary = "Получить дополнительный материал")
  @PreAuthorize("hasAnyRole('STUDENT','TEACHER','ADMIN')")
  public Api.MaterialView material(@PathVariable @Positive(message = "Некорректный id") long id) {
    return service.material(id);
  }

  /** Добавить материал урока. */
  @PostMapping("/lessons/{id}/materials")
  @Operation(summary = "Добавить материал урока")
  @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
  @ResponseStatus(HttpStatus.CREATED)
  public Api.MaterialView createMaterial(
      @PathVariable @Positive(message = "Некорректный id") long id,
      @RequestBody @Valid Api.LinkInput input) {
    return service.saveMaterial(id, null, input);
  }

  /** Изменить материал урока. */
  @PutMapping("/lessons/{lessonId}/materials/{id}")
  @Operation(summary = "Изменить материал урока")
  @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
  public Api.MaterialView updateMaterial(
      @PathVariable long lessonId,
      @PathVariable @Positive(message = "Некорректный id") long id,
      @RequestBody @Valid Api.LinkInput input) {
    return service.saveMaterial(lessonId, id, input);
  }

  /** Удалить дополнительный материал. */
  @DeleteMapping("/materials/{id}")
  @Operation(summary = "Удалить дополнительный материал")
  @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void deleteMaterial(@PathVariable @Positive(message = "Некорректный id") long id) {
    service.deleteMaterial(id);
  }
}
