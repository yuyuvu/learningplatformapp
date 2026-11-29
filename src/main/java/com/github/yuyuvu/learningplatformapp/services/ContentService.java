package com.github.yuyuvu.learningplatformapp.services;

import com.github.yuyuvu.learningplatformapp.controllers.Api;
import java.time.Instant;
import java.util.List;

/** Сервис для управления модулями, уроками, материалами и расписанием. */
public interface ContentService {
  /** Получаем модули курса в учебном порядке. */
  List<Api.ModuleView> modules(long courseId);

  /** Получаем данные одного модуля после проверки доступа к курсу. */
  Api.ModuleView module(long id);

  /** Добавляем или изменяем модуль в указанном курсе. */
  Api.ModuleView saveModule(long courseId, Long id, Api.ModuleInput input);

  /** Удаляем модуль, если на курс ещё не записались студенты. */
  void deleteModule(long id);

  /** Получаем уроки модуля в заданном преподавателем порядке. */
  List<Api.LessonView> lessons(long moduleId);

  /** Получаем текст урока для студента или преподавателя курса. */
  Api.LessonView lesson(long id);

  /** Сохраняем урок и проверяем, что он относится к указанному модулю. */
  Api.LessonView saveLesson(long moduleId, Long id, Api.LessonInput input);

  /** Удаляем урок только в курсе без записей студентов. */
  void deleteLesson(long id);

  /** Получаем дополнительные материалы урока после проверки доступа. */
  List<Api.MaterialView> materials(long lessonId);

  /** Получаем отдельную ссылку на материал урока. */
  Api.MaterialView material(long id);

  /** Добавляем или изменяем ссылку на дополнительный материал урока. */
  Api.MaterialView saveMaterial(long lessonId, Long id, Api.LinkInput input);

  /** Удаляем дополнительный материал с проверкой преподавателя курса. */
  void deleteMaterial(long id);

  /** Получаем занятия курса, которые пересекают запрошенный период. */
  List<Api.ScheduleView> schedules(long courseId, Instant start, Instant end);

  /** Получаем время занятия и ссылку на встречу. */
  Api.ScheduleView schedule(long id);

  /** Проверяем длительность занятия и сохраняем его в расписании урока. */
  Api.ScheduleView saveSchedule(long lessonId, Long id, Api.ScheduleInput input);

  /** Удаляем занятие из расписания после проверки прав на курс. */
  void deleteSchedule(long id);
}
