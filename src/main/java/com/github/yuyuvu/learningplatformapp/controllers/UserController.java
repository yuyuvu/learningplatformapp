package com.github.yuyuvu.learningplatformapp.controllers;

import com.github.yuyuvu.learningplatformapp.services.UserService;
import com.github.yuyuvu.learningplatformapp.support.PageDto;
import com.github.yuyuvu.learningplatformapp.support.Pages;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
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

/** Управление пользователями. */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Пользователи")
public class UserController {
  private final UserService service;

  /** Регистрация студента. */
  @PostMapping("/auth/register")
  @Operation(summary = "Регистрация студента")
  @SecurityRequirements
  @ResponseStatus(HttpStatus.CREATED)
  public Api.Token register(@RequestBody @Valid Api.Register input) {
    return service.register(input);
  }

  /** Вход и получение токена. */
  @PostMapping("/auth/login")
  @Operation(summary = "Вход и получение токена")
  @SecurityRequirements
  public Api.Token login(@RequestBody @Valid Api.Login input) {
    return service.login(input);
  }

  /** Получить свою учётную запись. */
  @GetMapping("/users/me")
  @Operation(summary = "Получить свою учётную запись")
  @PreAuthorize("hasAnyRole('STUDENT','TEACHER','ADMIN')")
  public Api.UserView me() {
    return service.me();
  }

  /** Получить пользователей. */
  @GetMapping("/users")
  @Operation(summary = "Получить пользователей")
  @PreAuthorize("hasAnyRole('ADMIN')")
  public PageDto<Api.UserView> users(
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size,
      @RequestParam(defaultValue = "id") String sort,
      @RequestParam(defaultValue = "asc") String direction) {
    return service.list(Pages.of(page, size, sort, direction, "id"));
  }

  /** Получить пользователя по id. */
  @GetMapping("/users/{id}")
  @Operation(summary = "Получить пользователя по id")
  @PreAuthorize("hasAnyRole('ADMIN')")
  public Api.UserView get(@PathVariable @Positive(message = "Некорректный id") long id) {
    return service.get(id);
  }

  /** Создать пользователя с нужной ролью. */
  @PostMapping("/users")
  @Operation(summary = "Создать пользователя с нужной ролью")
  @PreAuthorize("hasAnyRole('ADMIN')")
  @ResponseStatus(HttpStatus.CREATED)
  public Api.UserView create(@RequestBody @Valid Api.UserInput input) {
    return service.create(input);
  }

  /** Изменить пользователя. */
  @PutMapping("/users/{id}")
  @Operation(summary = "Изменить пользователя")
  @PreAuthorize("hasAnyRole('ADMIN')")
  public Api.UserView update(
      @PathVariable @Positive(message = "Некорректный id") long id,
      @RequestBody @Valid Api.UserInput input) {
    return service.update(id, input);
  }

  /** Отключить пользователя с сохранением истории. */
  @DeleteMapping("/users/{id}")
  @Operation(summary = "Отключить пользователя с сохранением истории")
  @PreAuthorize("hasAnyRole('ADMIN')")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void delete(@PathVariable @Positive(message = "Некорректный id") long id) {
    service.delete(id);
  }

  /** Получить свой профиль. */
  @GetMapping("/users/me/profile")
  @Operation(summary = "Получить свой профиль")
  @PreAuthorize("hasAnyRole('STUDENT','TEACHER','ADMIN')")
  public Api.ProfileView profile() {
    return service.profile();
  }

  /** Создать или изменить свой профиль. */
  @PutMapping("/users/me/profile")
  @Operation(summary = "Создать или изменить свой профиль")
  @PreAuthorize("hasAnyRole('STUDENT','TEACHER','ADMIN')")
  public Api.ProfileView saveProfile(@RequestBody @Valid Api.ProfileInput input) {
    return service.saveProfile(input);
  }

  /** Удалить свой профиль. */
  @DeleteMapping("/users/me/profile")
  @Operation(summary = "Удалить свой профиль")
  @PreAuthorize("hasAnyRole('STUDENT','TEACHER','ADMIN')")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void deleteProfile() {
    service.deleteProfile();
  }
}
