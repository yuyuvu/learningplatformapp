package com.github.yuyuvu.learningplatformapp.services.impl;

import com.github.yuyuvu.learningplatformapp.controllers.Api;
import com.github.yuyuvu.learningplatformapp.entities.Category;
import com.github.yuyuvu.learningplatformapp.entities.Course;
import com.github.yuyuvu.learningplatformapp.entities.Tag;
import com.github.yuyuvu.learningplatformapp.entities.User;
import com.github.yuyuvu.learningplatformapp.repositories.CategoryRepository;
import com.github.yuyuvu.learningplatformapp.repositories.CourseModuleRepository;
import com.github.yuyuvu.learningplatformapp.repositories.CourseRepository;
import com.github.yuyuvu.learningplatformapp.repositories.EnrollmentRepository;
import com.github.yuyuvu.learningplatformapp.repositories.TagRepository;
import com.github.yuyuvu.learningplatformapp.repositories.UserRepository;
import com.github.yuyuvu.learningplatformapp.security.Access;
import com.github.yuyuvu.learningplatformapp.services.CatalogService;
import com.github.yuyuvu.learningplatformapp.support.ApiException;
import com.github.yuyuvu.learningplatformapp.support.ApiMapper;
import com.github.yuyuvu.learningplatformapp.support.PageDto;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Сервис для управления каталогом курсов, категориями и тегами. */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class CatalogServiceImpl implements CatalogService {

  private final CourseRepository courses;
  private final UserRepository users;
  private final CategoryRepository categories;
  private final TagRepository tags;
  private final CourseModuleRepository modules;
  private final EnrollmentRepository enrollments;
  private final Access access;
  private final ApiMapper mapper;

  /** Получаем доступные пользователю курсы с фильтрами и выводом по страницам. */
  @Override
  public PageDto<Api.CourseView> courses(String query, Long categoryId, Long tagId, Pageable page) {
    var user = access.current();
    org.springframework.data.jpa.domain.Specification<Course> spec =
        (r, q, b) -> {
          var filters = new ArrayList<jakarta.persistence.criteria.Predicate>();
          if (!user.getRole().equals("ADMIN"))
            filters.add(
                user.getRole().equals("TEACHER")
                    ? b.or(
                        b.isTrue(r.get("published")),
                        b.equal(r.get("teacher").get("id"), user.getId()))
                    : b.isTrue(r.get("published")));
          if (query != null && !query.isBlank())
            filters.add(
                b.like(
                    b.lower(r.get("title")),
                    "%" + escape(query.toLowerCase(Locale.ROOT)) + "%",
                    '\\'));
          if (categoryId != null) filters.add(b.equal(r.get("category").get("id"), categoryId));
          if (tagId != null) {
            filters.add(b.equal(r.join("tags").get("id"), tagId));
          }
          return b.and(filters.toArray(jakarta.persistence.criteria.Predicate[]::new));
        };
    return PageDto.from(courses.findAll(spec, page).map(mapper::course));
  }

  /** Обрабатываем специальные символы поиска, чтобы они воспринимались как обычный текст. */
  private String escape(String query) {
    return query.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
  }

  /** Получаем карточку курса, его теги и модули без загрузки всего учебного содержимого. */
  @Override
  public Api.CourseDetails course(long id) {
    var c = courses.details(id).orElseThrow(ApiException::missing);
    access.browse(c);
    return new Api.CourseDetails(
        mapper.course(c),
        c.getTags().stream()
            .sorted(java.util.Comparator.comparing(Tag::getId))
            .map(mapper::tag)
            .toList(),
        modules.findByCourseIdOrderByOrderIndexAsc(id).stream().map(mapper::module).toList());
  }

  /** Создаём курс с категорией, преподавателем и выбранными тегами. */
  @Override
  @Transactional
  public Api.CourseView create(Api.CourseInput r) {
    var actor = access.current();
    if (!actor.getRole().equals("ADMIN")
        && (!actor.getRole().equals("TEACHER") || !actor.getId().equals(r.teacherId())))
      throw new AccessDeniedException("Нельзя создать курс другого преподавателя");
    var c = new Course();
    fill(c, r);
    courses.saveAndFlush(c);
    log.atInfo().addKeyValue("courseId", c.getId()).log("Создан курс");
    return mapper.course(c);
  }

  /** Изменяем курс, передачу другому преподавателю разрешаем только администратору. */
  @Override
  @Transactional
  public Api.CourseView update(long id, Api.CourseInput r) {
    var c = courses.lock(id).orElseThrow(ApiException::missing);
    access.manage(c);
    if (!c.getTeacher().getId().equals(r.teacherId())) access.admin();
    fill(c, r);
    courses.flush();
    return mapper.course(c);
  }

  /** Заполняем данные курса и проверяем преподавателя, категорию и теги. */
  private void fill(Course c, Api.CourseInput r) {
    var teacher =
        users
            .findById(r.teacherId())
            .filter(User::isActive)
            .filter(u -> u.getRole().equals("TEACHER"))
            .orElseThrow(() -> ApiException.invalid("Выберите действующего преподавателя"));
    c.setTeacher(teacher);
    c.setCategory(categories.findById(r.categoryId()).orElseThrow(ApiException::missing));
    c.setTitle(r.title().strip());
    c.setDescription(r.description());
    c.setPublished(r.published());
    var selected = tags.findAllById(r.tagIds());
    if (selected.size() != r.tagIds().size()) throw ApiException.invalid("Один из тегов не найден");
    c.setTags(new java.util.LinkedHashSet<>(selected));
  }

  /** Удаляем курс и его содержимое, если на него ещё не записались студенты. */
  @Override
  @Transactional
  public void delete(long id) {
    var c = courses.lock(id).orElseThrow(ApiException::missing);
    access.manage(c);
    if (enrollments.existsByCourseId(id))
      throw ApiException.conflict("Нельзя удалить курс с записями студентов");
    courses.delete(c);
    courses.flush();
    log.atInfo().addKeyValue("courseId", id).log("Курс удалён");
  }

  /** Получаем список категорий в порядке идентификаторов. */
  @Override
  public List<Api.NamedView> categories() {
    access.current();
    return categories.findAll(org.springframework.data.domain.Sort.by("id")).stream()
        .map(mapper::category)
        .toList();
  }

  /** Получаем отдельную категорию по идентификатору. */
  @Override
  public Api.NamedView category(long id) {
    access.current();
    return mapper.category(categories.findById(id).orElseThrow(ApiException::missing));
  }

  /** Создаём или изменяем категорию с проверкой повторяющегося названия. */
  @Override
  @Transactional
  public Api.NamedView saveCategory(Long id, Api.NameInput r) {
    access.admin();
    var c =
        id == null ? new Category() : categories.findById(id).orElseThrow(ApiException::missing);
    if ((id == null
        ? categories.existsByNameIgnoreCase(r.name().strip())
        : categories.existsByNameIgnoreCaseAndIdNot(r.name().strip(), id)))
      throw ApiException.conflict("Категория с таким названием уже существует");
    c.setName(r.name().strip());
    return mapper.category(categories.saveAndFlush(c));
  }

  /** Удаляем категорию, только если она не используется курсами. */
  @Override
  @Transactional
  public void deleteCategory(long id) {
    access.admin();
    var c = categories.findById(id).orElseThrow(ApiException::missing);
    if (courses.existsByCategoryId(id))
      throw ApiException.conflict("Категория используется курсами");
    categories.delete(c);
    categories.flush();
  }

  /** Получаем список тегов для поиска и заполнения курсов. */
  @Override
  public List<Api.NamedView> tags() {
    access.current();
    return tags.findAll(org.springframework.data.domain.Sort.by("id")).stream()
        .map(mapper::tag)
        .toList();
  }

  /** Получаем отдельный тег по идентификатору. */
  @Override
  public Api.NamedView tag(long id) {
    access.current();
    return mapper.tag(tags.findById(id).orElseThrow(ApiException::missing));
  }

  /** Сохраняем тег и проверяем уникальность его названия. */
  @Override
  @Transactional
  public Api.NamedView saveTag(Long id, Api.NameInput r) {
    access.admin();
    var t = id == null ? new Tag() : tags.findById(id).orElseThrow(ApiException::missing);
    if ((id == null
        ? tags.existsByNameIgnoreCase(r.name().strip())
        : tags.existsByNameIgnoreCaseAndIdNot(r.name().strip(), id)))
      throw ApiException.conflict("Тег с таким названием уже существует");
    t.setName(r.name().strip());
    return mapper.tag(tags.saveAndFlush(t));
  }

  /** Удаляем тег, который не используется ни в одном курсе. */
  @Override
  @Transactional
  public void deleteTag(long id) {
    access.admin();
    var t = tags.findById(id).orElseThrow(ApiException::missing);
    if (!t.getCourses().isEmpty()) throw ApiException.conflict("Тег используется курсами");
    tags.delete(t);
    tags.flush();
  }
}
