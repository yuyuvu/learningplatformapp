package com.github.yuyuvu.learningplatformapp.controllers;

import com.github.yuyuvu.learningplatformapp.services.CatalogService;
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
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Управление каталогом курсов. */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Каталог курсов")
public class CourseController {
  private final CatalogService service;

  /** Поиск курсов по названию, категории и тегу. */
  @GetMapping("/courses")
  @Operation(summary = "Поиск курсов по названию, категории и тегу")
  @PreAuthorize("hasAnyRole('STUDENT','TEACHER','ADMIN')")
  public PageDto<Api.CourseView> courses(
      @RequestParam(required = false) String query,
      @RequestParam(required = false) Long categoryId,
      @RequestParam(required = false) Long tagId,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size,
      @RequestParam(defaultValue = "id") String sort,
      @RequestParam(defaultValue = "asc") String direction) {
    return service.courses(
        query, categoryId, tagId, Pages.of(page, size, sort, direction, "id", "title"));
  }

  /** Получить курс с модулями и тегами. */
  @GetMapping("/courses/{id}")
  @Operation(summary = "Получить курс с модулями и тегами")
  @PreAuthorize("hasAnyRole('STUDENT','TEACHER','ADMIN')")
  public Api.CourseDetails course(@PathVariable @Positive(message = "Некорректный id") long id) {
    return service.course(id);
  }

  /** Создать курс. */
  @PostMapping("/courses")
  @Operation(summary = "Создать курс")
  @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
  @ResponseStatus(HttpStatus.CREATED)
  public Api.CourseView create(@RequestBody @Valid Api.CourseInput input) {
    return service.create(input);
  }

  /** Изменить курс. */
  @PutMapping("/courses/{id}")
  @Operation(summary = "Изменить курс")
  @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
  public Api.CourseView update(
      @PathVariable @Positive(message = "Некорректный id") long id,
      @RequestBody @Valid Api.CourseInput input) {
    return service.update(id, input);
  }

  /** Удалить курс без записей студентов. */
  @DeleteMapping("/courses/{id}")
  @Operation(summary = "Удалить курс без записей студентов")
  @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void delete(@PathVariable @Positive(message = "Некорректный id") long id) {
    service.delete(id);
  }

  /** Получить категории. */
  @GetMapping("/categories")
  @Operation(summary = "Получить категории")
  @PreAuthorize("hasAnyRole('STUDENT','TEACHER','ADMIN')")
  public List<Api.NamedView> listCategory() {
    return service.categories();
  }

  /** Получить запись по id. */
  @GetMapping("/categories/{id}")
  @Operation(summary = "Получить запись по id")
  @PreAuthorize("hasAnyRole('STUDENT','TEACHER','ADMIN')")
  public Api.NamedView getCategory(@PathVariable @Positive(message = "Некорректный id") long id) {
    return service.category(id);
  }

  /** Добавить запись. */
  @PostMapping("/categories")
  @Operation(summary = "Добавить запись")
  @PreAuthorize("hasAnyRole('ADMIN')")
  @ResponseStatus(HttpStatus.CREATED)
  public Api.NamedView createCategory(@RequestBody @Valid Api.NameInput input) {
    return service.saveCategory(null, input);
  }

  /** Изменить запись. */
  @PutMapping("/categories/{id}")
  @Operation(summary = "Изменить запись")
  @PreAuthorize("hasAnyRole('ADMIN')")
  public Api.NamedView updateCategory(
      @PathVariable @Positive(message = "Некорректный id") long id,
      @RequestBody @Valid Api.NameInput input) {
    return service.saveCategory(id, input);
  }

  /** Удалить неиспользуемую запись. */
  @DeleteMapping("/categories/{id}")
  @Operation(summary = "Удалить неиспользуемую запись")
  @PreAuthorize("hasAnyRole('ADMIN')")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void deleteCategory(@PathVariable @Positive(message = "Некорректный id") long id) {
    service.deleteCategory(id);
  }

  /** Получить теги. */
  @GetMapping("/tags")
  @Operation(summary = "Получить теги")
  @PreAuthorize("hasAnyRole('STUDENT','TEACHER','ADMIN')")
  public List<Api.NamedView> listTag() {
    return service.tags();
  }

  /** Получить запись по id. */
  @GetMapping("/tags/{id}")
  @Operation(summary = "Получить запись по id")
  @PreAuthorize("hasAnyRole('STUDENT','TEACHER','ADMIN')")
  public Api.NamedView getTag(@PathVariable @Positive(message = "Некорректный id") long id) {
    return service.tag(id);
  }

  /** Добавить запись. */
  @PostMapping("/tags")
  @Operation(summary = "Добавить запись")
  @PreAuthorize("hasAnyRole('ADMIN')")
  @ResponseStatus(HttpStatus.CREATED)
  public Api.NamedView createTag(@RequestBody @Valid Api.NameInput input) {
    return service.saveTag(null, input);
  }

  /** Изменить запись. */
  @PutMapping("/tags/{id}")
  @Operation(summary = "Изменить запись")
  @PreAuthorize("hasAnyRole('ADMIN')")
  public Api.NamedView updateTag(
      @PathVariable @Positive(message = "Некорректный id") long id,
      @RequestBody @Valid Api.NameInput input) {
    return service.saveTag(id, input);
  }

  /** Удалить неиспользуемую запись. */
  @DeleteMapping("/tags/{id}")
  @Operation(summary = "Удалить неиспользуемую запись")
  @PreAuthorize("hasAnyRole('ADMIN')")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void deleteTag(@PathVariable @Positive(message = "Некорректный id") long id) {
    service.deleteTag(id);
  }
}
