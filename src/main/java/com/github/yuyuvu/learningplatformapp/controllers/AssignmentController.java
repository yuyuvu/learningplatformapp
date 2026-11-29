package com.github.yuyuvu.learningplatformapp.controllers;

import com.github.yuyuvu.learningplatformapp.services.AssignmentService;
import com.github.yuyuvu.learningplatformapp.support.PageDto;
import com.github.yuyuvu.learningplatformapp.support.Pages;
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
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Управление заданиями и решениями. */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Задания и решения")
public class AssignmentController {
  private final AssignmentService service;

  /** Получить задания урока. */
  @GetMapping("/lessons/{id}/assignments")
  @Operation(summary = "Получить задания урока")
  @PreAuthorize("hasAnyRole('STUDENT','TEACHER','ADMIN')")
  public List<Api.AssignmentView> assignments(
      @PathVariable @Positive(message = "Некорректный id") long id) {
    return service.assignments(id);
  }

  /** Получить задание. */
  @GetMapping("/assignments/{id}")
  @Operation(summary = "Получить задание")
  @PreAuthorize("hasAnyRole('STUDENT','TEACHER','ADMIN')")
  public Api.AssignmentView assignment(
      @PathVariable @Positive(message = "Некорректный id") long id) {
    return service.assignment(id);
  }

  /** Добавить задание. */
  @PostMapping("/lessons/{id}/assignments")
  @Operation(summary = "Добавить задание")
  @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
  @ResponseStatus(HttpStatus.CREATED)
  public Api.AssignmentView createAssignment(
      @PathVariable @Positive(message = "Некорректный id") long id,
      @RequestBody @Valid Api.AssignmentInput input) {
    return service.saveAssignment(id, null, input);
  }

  /** Изменить задание до получения решений. */
  @PutMapping("/lessons/{lessonId}/assignments/{id}")
  @Operation(summary = "Изменить задание до получения решений")
  @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
  public Api.AssignmentView updateAssignment(
      @PathVariable long lessonId,
      @PathVariable @Positive(message = "Некорректный id") long id,
      @RequestBody @Valid Api.AssignmentInput input) {
    return service.saveAssignment(lessonId, id, input);
  }

  /** Удалить задание без решений. */
  @DeleteMapping("/assignments/{id}")
  @Operation(summary = "Удалить задание без решений")
  @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void deleteAssignment(@PathVariable @Positive(message = "Некорректный id") long id) {
    service.deleteAssignment(id);
  }

  /** Отправить решение задания. */
  @PostMapping("/assignments/{id}/submissions")
  @Operation(summary = "Отправить решение задания")
  @PreAuthorize("hasAnyRole('STUDENT')")
  @ResponseStatus(HttpStatus.CREATED)
  public Api.SubmissionView submit(
      @PathVariable @Positive(message = "Некорректный id") long id,
      @RequestBody @Valid Api.WorkInput input) {
    return service.submit(id, input);
  }

  /** Получить решение с оценкой. */
  @GetMapping("/submissions/{id}")
  @Operation(summary = "Получить решение с оценкой")
  @PreAuthorize("hasAnyRole('STUDENT','TEACHER','ADMIN')")
  public Api.SubmissionView work(@PathVariable @Positive(message = "Некорректный id") long id) {
    return service.work(id);
  }

  /** Изменить своё непроверенное решение до срока сдачи. */
  @PutMapping("/submissions/{id}")
  @Operation(summary = "Изменить своё непроверенное решение до срока сдачи")
  @PreAuthorize("hasAnyRole('STUDENT')")
  public Api.SubmissionView updateWork(
      @PathVariable @Positive(message = "Некорректный id") long id,
      @RequestBody @Valid Api.WorkInput input) {
    return service.updateWork(id, input);
  }

  /** Удалить своё непроверенное решение до срока сдачи. */
  @DeleteMapping("/submissions/{id}")
  @Operation(summary = "Удалить своё непроверенное решение до срока сдачи")
  @PreAuthorize("hasAnyRole('STUDENT')")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void deleteWork(@PathVariable @Positive(message = "Некорректный id") long id) {
    service.deleteWork(id);
  }

  /** Оценить решение. */
  @PatchMapping("/submissions/{id}/grade")
  @Operation(summary = "Оценить решение")
  @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
  public Api.SubmissionView grade(
      @PathVariable @Positive(message = "Некорректный id") long id,
      @RequestBody @Valid Api.GradeInput input) {
    return service.grade(id, input);
  }

  /** Получить свои решения. */
  @GetMapping("/users/me/submissions")
  @Operation(summary = "Получить свои решения")
  @PreAuthorize("hasAnyRole('STUDENT')")
  public PageDto<Api.SubmissionView> myWorks(
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size,
      @RequestParam(defaultValue = "id") String sort,
      @RequestParam(defaultValue = "asc") String direction) {
    return service.myWorks(Pages.of(page, size, sort, direction, "id"));
  }

  /** Получить решения задания. */
  @GetMapping("/assignments/{id}/submissions")
  @Operation(summary = "Получить решения задания")
  @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
  public PageDto<Api.SubmissionView> works(
      @PathVariable @Positive(message = "Некорректный id") long id,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size,
      @RequestParam(defaultValue = "id") String sort,
      @RequestParam(defaultValue = "asc") String direction) {
    return service.works(id, Pages.of(page, size, sort, direction, "id"));
  }
}
