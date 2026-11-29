package com.github.yuyuvu.learningplatformapp.services;

import com.github.yuyuvu.learningplatformapp.controllers.Api;
import com.github.yuyuvu.learningplatformapp.support.PageDto;
import org.springframework.data.domain.Pageable;

/** Сервис для записи на курсы, отметок об изучении уроков и отзывов. */
public interface LearningService {
  /** Записываем текущего студента на опубликованный курс без создания повторной записи. */
  Api.EnrollmentView enroll(long courseId);

  /** Удаляем запись на курс, если у студента ещё нет прогресса и результатов по нему. */
  void withdraw(long courseId);

  /** Получаем страницу курсов, на которые записан текущий студент. */
  PageDto<Api.EnrollmentView> myCourses(Pageable page);

  /** Получаем записи студентов курса для его преподавателя или администратора. */
  PageDto<Api.EnrollmentView> students(long courseId, Pageable page);

  /** Получаем количество изученных уроков и состояние обучения текущего студента. */
  Api.ProgressView progress(long courseId);

  /** Сохраняем отметку об изучении урока, повторный запрос не создаёт дубль. */
  Api.ProgressView completeLesson(long lessonId);

  /** Снимаем отметку об изучении урока до завершения обучения. */
  Api.ProgressView resetLesson(long lessonId);

  /** Проверяем уроки, оценки заданий и результаты тестов перед завершением курса. */
  Api.EnrollmentView completeCourse(long courseId);

  /** Получаем страницу отзывов о доступном пользователю курсе. */
  PageDto<Api.ReviewView> reviews(long courseId, Pageable page);

  /** Получаем отдельный отзыв с проверкой доступности курса. */
  Api.ReviewView review(long id);

  /** Сохраняем один отзыв студента после завершения обучения на курсе. */
  Api.ReviewView saveReview(long courseId, Api.ReviewInput input);

  /** Удаляем собственный отзыв или разрешаем удаление администратору. */
  void deleteReview(long id);
}
