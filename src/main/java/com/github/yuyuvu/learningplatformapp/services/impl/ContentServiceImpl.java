package com.github.yuyuvu.learningplatformapp.services.impl;

import com.github.yuyuvu.learningplatformapp.controllers.Api;
import com.github.yuyuvu.learningplatformapp.entities.Course;
import com.github.yuyuvu.learningplatformapp.entities.CourseModule;
import com.github.yuyuvu.learningplatformapp.entities.Lesson;
import com.github.yuyuvu.learningplatformapp.entities.LessonMaterial;
import com.github.yuyuvu.learningplatformapp.entities.LessonSchedule;
import com.github.yuyuvu.learningplatformapp.repositories.CourseModuleRepository;
import com.github.yuyuvu.learningplatformapp.repositories.CourseRepository;
import com.github.yuyuvu.learningplatformapp.repositories.EnrollmentRepository;
import com.github.yuyuvu.learningplatformapp.repositories.LessonMaterialRepository;
import com.github.yuyuvu.learningplatformapp.repositories.LessonRepository;
import com.github.yuyuvu.learningplatformapp.repositories.LessonScheduleRepository;
import com.github.yuyuvu.learningplatformapp.security.Access;
import com.github.yuyuvu.learningplatformapp.services.ContentService;
import com.github.yuyuvu.learningplatformapp.support.ApiException;
import com.github.yuyuvu.learningplatformapp.support.ApiMapper;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Сервис для управления модулями, уроками, материалами и расписанием. */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class ContentServiceImpl implements ContentService {

  private final CourseRepository courses;
  private final CourseModuleRepository modules;
  private final LessonRepository lessons;
  private final LessonMaterialRepository materials;
  private final LessonScheduleRepository schedules;
  private final EnrollmentRepository enrollments;
  private final Access access;
  private final ApiMapper mapper;

  /** Получаем модули курса в учебном порядке. */
  @Override
  public List<Api.ModuleView> modules(long courseId) {
    var c = courses.findById(courseId).orElseThrow(ApiException::missing);
    access.study(c);
    return modules.findByCourseIdOrderByOrderIndexAsc(courseId).stream()
        .map(mapper::module)
        .toList();
  }

  /** Получаем данные одного модуля после проверки доступа к курсу. */
  @Override
  public Api.ModuleView module(long id) {
    var m = modules.findById(id).orElseThrow(ApiException::missing);
    access.study(m.getCourse());
    return mapper.module(m);
  }

  /** Добавляем или изменяем модуль в указанном курсе. */
  @Override
  @Transactional
  public Api.ModuleView saveModule(long courseId, Long id, Api.ModuleInput r) {
    var c = manage(courseId);
    var m =
        id == null ? new CourseModule() : modules.findById(id).orElseThrow(ApiException::missing);
    if (id != null && !m.getCourse().getId().equals(courseId)) throw ApiException.missing();
    m.setCourse(c);
    m.setTitle(r.title().strip());
    m.setOrderIndex(r.orderIndex());
    return mapper.module(modules.saveAndFlush(m));
  }

  /** Удаляем модуль, если на курс ещё не записались студенты. */
  @Override
  @Transactional
  public void deleteModule(long id) {
    var m = modules.findById(id).orElseThrow(ApiException::missing);
    var c = manage(m.getCourse().getId());
    protect(c);
    modules.delete(m);
    modules.flush();
  }

  /** Получаем уроки модуля в заданном преподавателем порядке. */
  @Override
  public List<Api.LessonView> lessons(long moduleId) {
    var m = modules.findById(moduleId).orElseThrow(ApiException::missing);
    access.study(m.getCourse());
    return lessons.findByModuleIdOrderByOrderIndexAsc(moduleId).stream()
        .map(mapper::lesson)
        .toList();
  }

  /** Получаем текст урока для студента или преподавателя курса. */
  @Override
  public Api.LessonView lesson(long id) {
    var l = lessons.findById(id).orElseThrow(ApiException::missing);
    access.study(l.getModule().getCourse());
    return mapper.lesson(l);
  }

  /** Сохраняем урок и проверяем, что он относится к указанному модулю. */
  @Override
  @Transactional
  public Api.LessonView saveLesson(long moduleId, Long id, Api.LessonInput r) {
    var m = modules.findById(moduleId).orElseThrow(ApiException::missing);
    manage(m.getCourse().getId());
    var l = id == null ? new Lesson() : lessons.findById(id).orElseThrow(ApiException::missing);
    if (id != null && !l.getModule().getId().equals(moduleId)) throw ApiException.missing();
    l.setModule(m);
    l.setTitle(r.title().strip());
    l.setContent(r.content());
    l.setOrderIndex(r.orderIndex());
    return mapper.lesson(lessons.saveAndFlush(l));
  }

  /** Удаляем урок только в курсе без записей студентов. */
  @Override
  @Transactional
  public void deleteLesson(long id) {
    var l = lessons.findById(id).orElseThrow(ApiException::missing);
    var c = manage(l.getModule().getCourse().getId());
    protect(c);
    lessons.delete(l);
    lessons.flush();
  }

  /** Получаем дополнительные материалы урока после проверки доступа. */
  @Override
  public List<Api.MaterialView> materials(long lessonId) {
    var l = lessons.findById(lessonId).orElseThrow(ApiException::missing);
    access.study(l.getModule().getCourse());
    return materials.findByLessonIdOrderById(lessonId).stream().map(mapper::material).toList();
  }

  /** Получаем отдельную ссылку на материал урока. */
  @Override
  public Api.MaterialView material(long id) {
    var m = materials.findById(id).orElseThrow(ApiException::missing);
    access.study(m.getLesson().getModule().getCourse());
    return mapper.material(m);
  }

  /** Добавляем или изменяем ссылку на дополнительный материал урока. */
  @Override
  @Transactional
  public Api.MaterialView saveMaterial(long lessonId, Long id, Api.LinkInput r) {
    var l = lessons.findById(lessonId).orElseThrow(ApiException::missing);
    manage(l.getModule().getCourse().getId());
    var m =
        id == null
            ? new LessonMaterial()
            : materials.findById(id).orElseThrow(ApiException::missing);
    if (id != null && !m.getLesson().getId().equals(lessonId)) throw ApiException.missing();
    m.setLesson(l);
    m.setTitle(r.title().strip());
    m.setUrl(r.url());
    return mapper.material(materials.saveAndFlush(m));
  }

  /** Удаляем дополнительный материал с проверкой преподавателя курса. */
  @Override
  @Transactional
  public void deleteMaterial(long id) {
    var m = materials.findById(id).orElseThrow(ApiException::missing);
    manage(m.getLesson().getModule().getCourse().getId());
    materials.delete(m);
  }

  /** Получаем занятия курса, которые пересекают запрошенный период. */
  @Override
  public List<Api.ScheduleView> schedules(long courseId, Instant start, Instant end) {
    var c = courses.findById(courseId).orElseThrow(ApiException::missing);
    access.study(c);
    if (start == null
        || end == null
        || !end.isAfter(start)
        || java.time.Duration.between(start, end).compareTo(java.time.Duration.ofDays(366)) > 0)
      throw ApiException.invalid(
          "Укажите период расписания от одного момента до следующего, не более 366 дней");
    return schedules.calendar(courseId, start, end).stream().map(mapper::schedule).toList();
  }

  /** Получаем время занятия и ссылку на встречу. */
  @Override
  public Api.ScheduleView schedule(long id) {
    var s = schedules.findById(id).orElseThrow(ApiException::missing);
    access.study(s.getLesson().getModule().getCourse());
    return mapper.schedule(s);
  }

  /** Проверяем длительность занятия и сохраняем его в расписании урока. */
  @Override
  @Transactional
  public Api.ScheduleView saveSchedule(long lessonId, Long id, Api.ScheduleInput r) {
    var l = lessons.findById(lessonId).orElseThrow(ApiException::missing);
    manage(l.getModule().getCourse().getId());
    if (!r.endsAt().isAfter(r.startsAt())
        || java.time.Duration.between(r.startsAt(), r.endsAt())
                .compareTo(java.time.Duration.ofHours(24))
            > 0) throw ApiException.invalid("Занятие должно длиться больше нуля и не более суток");
    var s =
        id == null
            ? new LessonSchedule()
            : schedules.findById(id).orElseThrow(ApiException::missing);
    if (id != null && !s.getLesson().getId().equals(lessonId)) throw ApiException.missing();
    s.setLesson(l);
    s.setStartsAt(r.startsAt());
    s.setEndsAt(r.endsAt());
    s.setMeetingUrl(r.meetingUrl());
    return mapper.schedule(schedules.saveAndFlush(s));
  }

  /** Удаляем занятие из расписания после проверки прав на курс. */
  @Override
  @Transactional
  public void deleteSchedule(long id) {
    var s = schedules.findById(id).orElseThrow(ApiException::missing);
    manage(s.getLesson().getModule().getCourse().getId());
    schedules.delete(s);
  }

  /** Блокируем строку курса и проверяем право преподавателя изменять его содержимое. */
  private Course manage(long id) {
    var c = courses.lock(id).orElseThrow(ApiException::missing);
    access.manage(c);
    return c;
  }

  /** Запрещаем удаление учебной структуры, если на курс записаны студенты. */
  private void protect(Course course) {
    if (enrollments.existsByCourseId(course.getId()))
      throw ApiException.conflict("Нельзя удалять учебную структуру курса с записями студентов");
  }
}
