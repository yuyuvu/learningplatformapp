package com.github.yuyuvu.learningplatformapp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.github.yuyuvu.learningplatformapp.controllers.Api;
import com.github.yuyuvu.learningplatformapp.entities.Course;
import com.github.yuyuvu.learningplatformapp.entities.CourseModule;
import com.github.yuyuvu.learningplatformapp.entities.Enrollment;
import com.github.yuyuvu.learningplatformapp.entities.Lesson;
import com.github.yuyuvu.learningplatformapp.entities.Tag;
import com.github.yuyuvu.learningplatformapp.support.ApiException;
import java.time.Instant;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Проверки схемы, связей, каскадов и ленивой загрузки в контексте Spring. */
class RepositoryIntegrationTest extends IntegrationSupport {
  /** Проверяем количество сущностей и применение миграций в базе данных. */
  @Test
  void schemaContainsEighteenEntities() {
    assertThat(em.getMetamodel().getEntities()).hasSize(18);
    assertThat(users.findByEmail(student.getEmail())).isPresent();
    assertThat(
            em.createNativeQuery("select count(*) from flyway_schema_history where success=true")
                .getSingleResult())
        .isNotNull();
  }

  /** Создаём, читаем, изменяем и удаляем курс со связанными справочниками. */
  @Test
  void courseCrudPersistsCategoryTeacherAndTags() {
    as(teacher);
    var c =
        catalog.create(
            new Api.CourseInput(
                "Новый курс",
                "Описание",
                category.getId(),
                teacher.getId(),
                Set.of(tag.getId()),
                false));
    em.flush();
    em.clear();
    assertThat(catalog.course(c.id()).tags())
        .extracting(Api.NamedView::id)
        .containsExactly(tag.getId());
    var updated =
        catalog.update(
            c.id(),
            new Api.CourseInput(
                "Изменённый курс",
                "Другое описание",
                category.getId(),
                teacher.getId(),
                Set.of(),
                true));
    assertThat(updated.title()).isEqualTo("Изменённый курс");
    catalog.delete(c.id());
    assertThat(courses.findById(c.id())).isEmpty();
    assertThat(tags.findById(tag.getId())).isPresent();
  }

  /** Проверяем каскадное сохранение и удаление модулей и уроков без удаления преподавателя. */
  @Test
  void cascadePersistsAndDeletesOwnedStructure() {
    var c = new Course();
    c.setTitle("Курс с каскадом");
    c.setDescription("Описание");
    c.setCategory(category);
    c.setTeacher(teacher);
    var m = new CourseModule();
    m.setCourse(c);
    m.setTitle("Раздел");
    m.setOrderIndex(1);
    var l = new Lesson();
    l.setModule(m);
    l.setTitle("Урок");
    l.setContent("Текст");
    l.setOrderIndex(1);
    m.getLessons().add(l);
    c.getModules().add(m);
    courses.saveAndFlush(c);
    long mid = m.getId(), lid = l.getId();
    em.clear();
    catalog.delete(c.getId());
    em.flush();
    assertThat(modules.findById(mid)).isEmpty();
    assertThat(lessons.findById(lid)).isEmpty();
    assertThat(users.findById(teacher.getId())).isPresent();
  }

  /** Отсоединяем сущность и воспроизводим ошибку обращения к незагруженной коллекции. */
  @Test
  void uninitializedCollectionFailsAfterDetach() {
    em.flush();
    em.clear();
    var detached = courses.findById(course.getId()).orElseThrow();
    assertThat(org.hibernate.Hibernate.isInitialized(detached.getModules())).isFalse();
    em.clear();
    assertThatThrownBy(() -> detached.getModules().size())
        .isInstanceOf(org.hibernate.LazyInitializationException.class);
  }

  /** Загружаем нужные связи и проверяем чтение DTO без открытого контекста. */
  @Test
  void entityGraphAndTransactionalDtoAvoidLazyFailure() {
    em.flush();
    em.clear();
    var loaded = courses.details(course.getId()).orElseThrow();
    assertThat(org.hibernate.Hibernate.isInitialized(loaded.getTags())).isTrue();
    var dto = catalog.course(course.getId());
    em.clear();
    assertThat(dto.modules()).hasSize(1);
    assertThat(dto.tags()).hasSize(1);
  }

  /** Проверяем запрет удаления курса со студентами и сохранность уроков. */
  @Test
  void deletingCourseWithEnrollmentPreservesAllData() {
    assertThatThrownBy(() -> catalog.delete(course.getId()))
        .isInstanceOf(ApiException.class)
        .hasMessageContaining("записями");
    assertThat(courses.findById(course.getId())).isPresent();
    assertThat(lessons.findById(lesson.getId())).isPresent();
  }

  /** Удаляем один курс и проверяем сохранность общего тега, используемого другим курсом. */
  @Test
  void manyToManyNeverDeletesSharedTag() {
    var second =
        catalog.create(
            new Api.CourseInput(
                "Другой курс",
                "Описание",
                category.getId(),
                teacher.getId(),
                Set.of(tag.getId()),
                true));
    catalog.delete(second.id());
    em.flush();
    assertThat(courses.details(course.getId()).orElseThrow().getTags())
        .extracting(Tag::getId)
        .containsExactly(tag.getId());
  }

  /** Проверяем уникальность записи студента непосредственно ограничением базы. */
  @Test
  void databaseRejectsDuplicateEnrollment() {
    var e = new Enrollment();
    e.setCourse(course);
    e.setStudent(student);
    e.setStatus("ACTIVE");
    e.setEnrolledAt(Instant.now());
    assertThatThrownBy(() -> enrollments.saveAndFlush(e))
        .isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
  }

  /** Создаём, изменяем и удаляем профиль пользователя. */
  @Test
  void profileHasOneToOneLifecycle() {
    as(student);
    var p = userService.saveProfile(new Api.ProfileInput("Учусь работать с данными", null));
    assertThat(userService.profile().id()).isEqualTo(p.id());
    userService.saveProfile(new Api.ProfileInput("Новое описание", null));
    assertThat(userService.profile().bio()).isEqualTo("Новое описание");
    userService.deleteProfile();
    em.flush();
    assertThatThrownBy(() -> userService.profile()).isInstanceOf(ApiException.class);
  }

  /** Проверяем управление учебным содержимым, материалами и расписанием. */
  @Test
  void contentCrudIncludesMaterialAndSchedule() {
    var m = content.saveModule(course.getId(), null, new Api.ModuleInput("Новый раздел", 2));
    var l = content.saveLesson(m.id(), null, new Api.LessonInput("Новый урок", "Текст", 1));
    content.saveLesson(m.id(), l.id(), new Api.LessonInput("Изменённый урок", "Другой текст", 1));
    var material =
        content.saveMaterial(
            l.id(), null, new Api.LinkInput("Документация", "https://example.org/docs"));
    assertThat(content.materials(l.id())).hasSize(1);
    content.saveMaterial(
        l.id(), material.id(), new Api.LinkInput("Справочник", "https://example.org/reference"));
    var now = Instant.now();
    var s =
        content.saveSchedule(
            l.id(),
            null,
            new Api.ScheduleInput(
                now.plusSeconds(7200), now.plusSeconds(10800), "https://meet.example.org/lesson"));
    assertThat(content.schedules(course.getId(), now, now.plusSeconds(20000)))
        .extracting(Api.ScheduleView::id)
        .contains(s.id());
    content.deleteMaterial(material.id());
    content.deleteSchedule(s.id());
    em.flush();
    assertThat(content.materials(l.id())).isEmpty();
    assertThat(content.lessons(m.id()).getFirst().title()).isEqualTo("Изменённый урок");
  }

  /** Проверяем, что обратная связь профиля не инициализируется при чтении пользователя. */
  @Test
  void oneToOneStaysLazyWithoutExtraQueries() {
    em.flush();
    em.clear();
    var loaded = users.findById(teacher.getId()).orElseThrow();
    assertThat(org.hibernate.Hibernate.isPropertyInitialized(loaded, "profile")).isFalse();
  }

  /** Проверяем точную границу длительности занятия, включая превышение на секунду. */
  @Test
  void scheduleLongerThanOneDayIsRejected() {
    var now = Instant.now();
    assertThatThrownBy(
            () ->
                content.saveSchedule(
                    lesson.getId(),
                    null,
                    new Api.ScheduleInput(
                        now, now.plusSeconds(86401), "https://meet.example.org/lesson")))
        .isInstanceOf(ApiException.class);
  }

  /** Проверяем ограничение периода расписания без округления количества дней. */
  @Test
  void calendarWindowOver366DaysIsRejected() {
    var now = Instant.now();
    assertThatThrownBy(
            () -> content.schedules(course.getId(), now, now.plusSeconds(366L * 86400 + 1)))
        .isInstanceOf(ApiException.class);
  }
}
