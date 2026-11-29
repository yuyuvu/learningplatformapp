package com.github.yuyuvu.learningplatformapp.controllers;

import com.github.yuyuvu.learningplatformapp.services.QuizService;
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

/** Управление тестами и результатами. */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Тесты и результаты")
public class QuizController {
  private final QuizService service;

  /** Получить тест модуля. */
  @GetMapping("/modules/{id}/quiz")
  @Operation(summary = "Получить тест модуля")
  @PreAuthorize("hasAnyRole('STUDENT','TEACHER','ADMIN')")
  public Api.QuizView moduleQuiz(@PathVariable @Positive(message = "Некорректный id") long id) {
    return service.moduleQuiz(id);
  }

  /** Получить вопросы теста. */
  @GetMapping("/quizzes/{id}")
  @Operation(summary = "Получить вопросы теста")
  @PreAuthorize("hasAnyRole('STUDENT','TEACHER','ADMIN')")
  public Api.QuizView quiz(@PathVariable @Positive(message = "Некорректный id") long id) {
    return service.quiz(id);
  }

  /** Создать тест с вопросами и вариантами. */
  @PostMapping("/modules/{id}/quiz")
  @Operation(summary = "Создать тест с вопросами и вариантами")
  @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
  @ResponseStatus(HttpStatus.CREATED)
  public Api.QuizView createQuiz(
      @PathVariable @Positive(message = "Некорректный id") long id,
      @RequestBody @Valid Api.QuizInput input) {
    return service.saveQuiz(id, null, input);
  }

  /** Изменить тест, вопросы и варианты до первой попытки. */
  @PutMapping("/modules/{moduleId}/quizzes/{id}")
  @Operation(summary = "Изменить тест, вопросы и варианты до первой попытки")
  @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
  public Api.QuizView updateQuiz(
      @PathVariable long moduleId,
      @PathVariable @Positive(message = "Некорректный id") long id,
      @RequestBody @Valid Api.QuizInput input) {
    return service.saveQuiz(moduleId, id, input);
  }

  /** Удалить тест без результатов. */
  @DeleteMapping("/quizzes/{id}")
  @Operation(summary = "Удалить тест без результатов")
  @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void deleteQuiz(@PathVariable @Positive(message = "Некорректный id") long id) {
    service.deleteQuiz(id);
  }

  /** Пройти тест и рассчитать результат. */
  @PostMapping("/quizzes/{id}/submissions")
  @Operation(summary = "Пройти тест и рассчитать результат")
  @PreAuthorize("hasAnyRole('STUDENT')")
  @ResponseStatus(HttpStatus.CREATED)
  public Api.QuizResult take(
      @PathVariable @Positive(message = "Некорректный id") long id,
      @RequestBody @Valid Api.QuizAnswers input) {
    return service.take(id, input);
  }

  /** Получить результат теста. */
  @GetMapping("/quiz-submissions/{id}")
  @Operation(summary = "Получить результат теста")
  @PreAuthorize("hasAnyRole('STUDENT','TEACHER','ADMIN')")
  public Api.QuizResult result(@PathVariable @Positive(message = "Некорректный id") long id) {
    return service.result(id);
  }

  /** Получить свои результаты тестов. */
  @GetMapping("/users/me/quiz-submissions")
  @Operation(summary = "Получить свои результаты тестов")
  @PreAuthorize("hasAnyRole('STUDENT')")
  public PageDto<Api.QuizResult> myResults(
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size,
      @RequestParam(defaultValue = "id") String sort,
      @RequestParam(defaultValue = "asc") String direction) {
    return service.myResults(Pages.of(page, size, sort, direction, "id"));
  }

  /** Получить результаты студентов по тесту. */
  @GetMapping("/quizzes/{id}/submissions")
  @Operation(summary = "Получить результаты студентов по тесту")
  @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
  public PageDto<Api.QuizResult> results(
      @PathVariable @Positive(message = "Некорректный id") long id,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size,
      @RequestParam(defaultValue = "id") String sort,
      @RequestParam(defaultValue = "asc") String direction) {
    return service.results(id, Pages.of(page, size, sort, direction, "id"));
  }
}
