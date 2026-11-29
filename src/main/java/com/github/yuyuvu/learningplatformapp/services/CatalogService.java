package com.github.yuyuvu.learningplatformapp.services;

import com.github.yuyuvu.learningplatformapp.controllers.Api;
import com.github.yuyuvu.learningplatformapp.support.PageDto;
import java.util.List;
import org.springframework.data.domain.Pageable;

/** Сервис для управления каталогом курсов, категориями и тегами. */
public interface CatalogService {
  /** Получаем доступные пользователю курсы с фильтрами и выводом по страницам. */
  PageDto<Api.CourseView> courses(String query, Long categoryId, Long tagId, Pageable page);

  /** Получаем карточку курса, его теги и модули без загрузки всего учебного содержимого. */
  Api.CourseDetails course(long id);

  /** Создаём курс с категорией, преподавателем и выбранными тегами. */
  Api.CourseView create(Api.CourseInput input);

  /** Изменяем курс, передачу другому преподавателю разрешаем только администратору. */
  Api.CourseView update(long id, Api.CourseInput input);

  /** Удаляем курс и его содержимое, если на него ещё не записались студенты. */
  void delete(long id);

  /** Получаем список категорий в порядке идентификаторов. */
  List<Api.NamedView> categories();

  /** Получаем отдельную категорию по идентификатору. */
  Api.NamedView category(long id);

  /** Создаём или изменяем категорию с проверкой повторяющегося названия. */
  Api.NamedView saveCategory(Long id, Api.NameInput input);

  /** Удаляем категорию, только если она не используется курсами. */
  void deleteCategory(long id);

  /** Получаем список тегов для поиска и заполнения курсов. */
  List<Api.NamedView> tags();

  /** Получаем отдельный тег по идентификатору. */
  Api.NamedView tag(long id);

  /** Сохраняем тег и проверяем уникальность его названия. */
  Api.NamedView saveTag(Long id, Api.NameInput input);

  /** Удаляем тег, который не используется ни в одном курсе. */
  void deleteTag(long id);
}
