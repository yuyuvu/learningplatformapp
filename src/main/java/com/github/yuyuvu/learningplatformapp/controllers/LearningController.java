package com.github.yuyuvu.learningplatformapp.controllers;

import com.github.yuyuvu.learningplatformapp.services.LearningService;
import com.github.yuyuvu.learningplatformapp.support.PageDto;
import com.github.yuyuvu.learningplatformapp.support.Pages;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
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

/** Управление обучением и отзывами. */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Обучение и отзывы")
public class LearningController {
  private final LearningService service;

  /** Записаться на курс. */
  @PostMapping("/courses/{id}/enrollments")
  @Operation(summary = "Записаться на курс")
  @PreAuthorize("hasAnyRole('STUDENT')")
  @ResponseStatus(HttpStatus.CREATED)
  public Api.EnrollmentView enroll(@PathVariable @Positive(message = "Некорректный id") long id) {
    return service.enroll(id);
  }

  /** Отписаться до начала выполнения работ. */
  @DeleteMapping("/courses/{id}/enrollments/me")
  @Operation(summary = "Отписаться до начала выполнения работ")
  @PreAuthorize("hasAnyRole('STUDENT')")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void withdraw(@PathVariable @Positive(message = "Некорректный id") long id) {
    service.withdraw(id);
  }

  /** Получить свои курсы. */
  @GetMapping("/users/me/enrollments")
  @Operation(summary = "Получить свои курсы")
  @PreAuthorize("hasAnyRole('STUDENT')")
  public PageDto<Api.EnrollmentView> myCourses(
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size,
      @RequestParam(defaultValue = "id") String sort,
      @RequestParam(defaultValue = "asc") String direction) {
    return service.myCourses(Pages.of(page, size, sort, direction, "id"));
  }

  /** Получить студентов курса. */
  @GetMapping("/courses/{id}/enrollments")
  @Operation(summary = "Получить студентов курса")
  @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
  public PageDto<Api.EnrollmentView> students(
      @PathVariable @Positive(message = "Некорректный id") long id,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size,
      @RequestParam(defaultValue = "id") String sort,
      @RequestParam(defaultValue = "asc") String direction) {
    return service.students(id, Pages.of(page, size, sort, direction, "id"));
  }

  /** Получить свой прогресс. */
  @GetMapping("/courses/{id}/progress")
  @Operation(summary = "Получить свой прогресс")
  @PreAuthorize("hasAnyRole('STUDENT')")
  public Api.ProgressView progress(@PathVariable @Positive(message = "Некорректный id") long id) {
    return service.progress(id);
  }

  /** Отметить урок изученным. */
  @PutMapping("/lessons/{id}/completion")
  @Operation(summary = "Отметить урок изученным")
  @PreAuthorize("hasAnyRole('STUDENT')")
  public Api.ProgressView completeLesson(
      @PathVariable @Positive(message = "Некорректный id") long id) {
    return service.completeLesson(id);
  }

  /** Снять отметку изученного урока. */
  @DeleteMapping("/lessons/{id}/completion")
  @Operation(summary = "Снять отметку изученного урока")
  @PreAuthorize("hasAnyRole('STUDENT')")
  public Api.ProgressView resetLesson(
      @PathVariable @Positive(message = "Некорректный id") long id) {
    return service.resetLesson(id);
  }

  /** Завершить обучение после выполнения всех условий. */
  @PostMapping("/courses/{id}/completion")
  @Operation(summary = "Завершить обучение после выполнения всех условий")
  @PreAuthorize("hasAnyRole('STUDENT')")
  public Api.EnrollmentView completeCourse(
      @PathVariable @Positive(message = "Некорректный id") long id) {
    return service.completeCourse(id);
  }

  /** Получить отзывы курса. */
  @GetMapping("/courses/{id}/reviews")
  @Operation(summary = "Получить отзывы курса")
  @PreAuthorize("hasAnyRole('STUDENT','TEACHER','ADMIN')")
  public PageDto<Api.ReviewView> reviews(
      @PathVariable @Positive(message = "Некорректный id") long id,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size,
      @RequestParam(defaultValue = "id") String sort,
      @RequestParam(defaultValue = "asc") String direction) {
    return service.reviews(id, Pages.of(page, size, sort, direction, "id"));
  }

  /** Получить отзыв. */
  @GetMapping("/reviews/{id}")
  @Operation(summary = "Получить отзыв")
  @PreAuthorize("hasAnyRole('STUDENT','TEACHER','ADMIN')")
  public Api.ReviewView review(@PathVariable @Positive(message = "Некорректный id") long id) {
    return service.review(id);
  }

  /** Оставить или изменить свой отзыв. */
  @PutMapping("/courses/{id}/reviews/me")
  @Operation(summary = "Оставить или изменить свой отзыв")
  @PreAuthorize("hasAnyRole('STUDENT')")
  public Api.ReviewView saveReview(
      @PathVariable @Positive(message = "Некорректный id") long id,
      @RequestBody @Valid Api.ReviewInput input) {
    return service.saveReview(id, input);
  }

  /** Удалить свой отзыв или отзыв администратором. */
  @DeleteMapping("/reviews/{id}")
  @Operation(summary = "Удалить свой отзыв или отзыв администратором")
  @PreAuthorize("hasAnyRole('STUDENT','ADMIN')")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void deleteReview(@PathVariable @Positive(message = "Некорректный id") long id) {
    service.deleteReview(id);
  }
}
