package com.github.yuyuvu.learningplatformapp.services.impl;

import com.github.yuyuvu.learningplatformapp.controllers.Api;
import com.github.yuyuvu.learningplatformapp.entities.CourseReview;
import com.github.yuyuvu.learningplatformapp.entities.Enrollment;
import com.github.yuyuvu.learningplatformapp.entities.LessonProgress;
import com.github.yuyuvu.learningplatformapp.entities.QuizSubmission;
import com.github.yuyuvu.learningplatformapp.repositories.AssignmentRepository;
import com.github.yuyuvu.learningplatformapp.repositories.CourseRepository;
import com.github.yuyuvu.learningplatformapp.repositories.CourseReviewRepository;
import com.github.yuyuvu.learningplatformapp.repositories.EnrollmentRepository;
import com.github.yuyuvu.learningplatformapp.repositories.LessonProgressRepository;
import com.github.yuyuvu.learningplatformapp.repositories.LessonRepository;
import com.github.yuyuvu.learningplatformapp.repositories.QuizRepository;
import com.github.yuyuvu.learningplatformapp.repositories.QuizSubmissionRepository;
import com.github.yuyuvu.learningplatformapp.repositories.SubmissionRepository;
import com.github.yuyuvu.learningplatformapp.security.Access;
import com.github.yuyuvu.learningplatformapp.services.LearningService;
import com.github.yuyuvu.learningplatformapp.support.ApiException;
import com.github.yuyuvu.learningplatformapp.support.ApiMapper;
import com.github.yuyuvu.learningplatformapp.support.PageDto;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Сервис для записи на курсы, отметок об изучении уроков и отзывов. */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class LearningServiceImpl implements LearningService {

  private final CourseRepository courses;
  private final EnrollmentRepository enrollments;
  private final LessonRepository lessons;
  private final LessonProgressRepository progress;
  private final AssignmentRepository assignments;
  private final SubmissionRepository submissions;
  private final QuizRepository quizzes;
  private final QuizSubmissionRepository results;
  private final CourseReviewRepository reviews;
  private final Access access;
  private final ApiMapper mapper;
  private final Clock clock;

  /** Записываем текущего студента на опубликованный курс без создания повторной записи. */
  @Override
  @Transactional
  public Api.EnrollmentView enroll(long courseId) {
    var c = courses.lock(courseId).orElseThrow(ApiException::missing);
    var user = access.current();
    if (!user.getRole().equals("STUDENT"))
      throw new AccessDeniedException("На курс может записаться студент");
    if (!c.isPublished()) throw ApiException.conflict("Курс ещё не опубликован");
    if (enrollments.findByCourseIdAndStudentId(courseId, user.getId()).isPresent())
      throw ApiException.conflict("Вы уже записаны на курс");
    var e = new Enrollment();
    e.setCourse(c);
    e.setStudent(user);
    e.setStatus("ACTIVE");
    e.setEnrolledAt(clock.instant());
    enrollments.saveAndFlush(e);
    log.atInfo()
        .addKeyValue("courseId", courseId)
        .addKeyValue("studentId", user.getId())
        .log("Студент записан на курс");
    return mapper.enrollment(e);
  }

  /** Удаляем запись на курс, если у студента ещё нет прогресса и результатов по нему. */
  @Override
  @Transactional
  public void withdraw(long courseId) {
    var c = courses.lock(courseId).orElseThrow(ApiException::missing);
    var e = access.enrollment(c);
    if (e.getStatus().equals("COMPLETED"))
      throw ApiException.conflict("Нельзя удалить запись о завершённом обучении");
    long student = e.getStudent().getId();
    if (progress.countCompleted(courseId, student) > 0
        || assignments.courseAssignments(courseId).stream()
            .anyMatch(
                a -> submissions.findByAssignmentIdAndStudentId(a.getId(), student).isPresent())
        || quizzes.courseQuizzes(courseId).stream()
            .anyMatch(q -> results.findByQuizIdAndStudentId(q.getId(), student).isPresent()))
      throw ApiException.conflict(
          "Нельзя отписаться от курса после начала выполнения работ или уроков");
    enrollments.delete(e);
  }

  /** Получаем страницу курсов, на которые записан текущий студент. */
  @Override
  public PageDto<Api.EnrollmentView> myCourses(Pageable page) {
    var user = access.current();
    if (!user.getRole().equals("STUDENT"))
      throw new AccessDeniedException("Операция доступна студенту");
    return PageDto.from(enrollments.findByStudentId(user.getId(), page).map(mapper::enrollment));
  }

  /** Получаем записи студентов курса для его преподавателя или администратора. */
  @Override
  public PageDto<Api.EnrollmentView> students(long courseId, Pageable page) {
    var c = courses.findById(courseId).orElseThrow(ApiException::missing);
    access.manage(c);
    return PageDto.from(enrollments.findByCourseId(courseId, page).map(mapper::enrollment));
  }

  /** Получаем количество изученных уроков и состояние обучения текущего студента. */
  @Override
  public Api.ProgressView progress(long courseId) {
    var c = courses.findById(courseId).orElseThrow(ApiException::missing);
    var e = access.enrollment(c);
    return progressView(e);
  }

  /** Собираем сведения о прогрессе по урокам и записи на курс. */
  private Api.ProgressView progressView(Enrollment e) {
    return new Api.ProgressView(
        e.getCourse().getId(),
        e.getStudent().getId(),
        progress.countCompleted(e.getCourse().getId(), e.getStudent().getId()),
        lessons.courseLessons(e.getCourse().getId()).size(),
        e.getStatus().equals("COMPLETED"));
  }

  /** Сохраняем отметку об изучении урока, повторный запрос не создаёт дубль. */
  @Override
  @Transactional
  public Api.ProgressView completeLesson(long lessonId) {
    var l = lessons.findById(lessonId).orElseThrow(ApiException::missing);
    var c = courses.lock(l.getModule().getCourse().getId()).orElseThrow(ApiException::missing);
    var e = access.active(c);
    if (progress.findByLessonIdAndStudentId(lessonId, e.getStudent().getId()).isEmpty()) {
      var p = new LessonProgress();
      p.setLesson(l);
      p.setStudent(e.getStudent());
      p.setCompletedAt(clock.instant());
      progress.saveAndFlush(p);
    }
    return progressView(e);
  }

  /** Снимаем отметку об изучении урока до завершения обучения. */
  @Override
  @Transactional
  public Api.ProgressView resetLesson(long lessonId) {
    var l = lessons.findById(lessonId).orElseThrow(ApiException::missing);
    var c = courses.lock(l.getModule().getCourse().getId()).orElseThrow(ApiException::missing);
    var e = access.active(c);
    progress
        .findByLessonIdAndStudentId(lessonId, e.getStudent().getId())
        .ifPresent(progress::delete);
    progress.flush();
    return progressView(e);
  }

  /** Проверяем уроки, оценки заданий и результаты тестов перед завершением курса. */
  @Override
  @Transactional
  public Api.EnrollmentView completeCourse(long courseId) {
    var c = courses.lock(courseId).orElseThrow(ApiException::missing);
    var e = access.enrollment(c);
    if (e.getStatus().equals("COMPLETED")) return mapper.enrollment(e);
    var lessonList = lessons.courseLessons(courseId);
    if (lessonList.isEmpty()
        || progress.countCompleted(courseId, e.getStudent().getId()) != lessonList.size())
      throw ApiException.conflict("Сначала изучите все уроки курса");
    for (var a : assignments.courseAssignments(courseId)) {
      var work = submissions.findByAssignmentIdAndStudentId(a.getId(), e.getStudent().getId());
      if (work.isEmpty()
          || work.get().getScore() == null
          || work.get().getScore() * 2 < a.getMaxScore())
        throw ApiException.conflict(
            "Не все задания проверены и сданы хотя бы на половину максимального балла");
    }
    for (var q : quizzes.courseQuizzes(courseId)) {
      if (results
          .findByQuizIdAndStudentId(q.getId(), e.getStudent().getId())
          .filter(QuizSubmission::isPassed)
          .isEmpty()) throw ApiException.conflict("Сначала успешно пройдите все тесты курса");
    }
    e.setStatus("COMPLETED");
    log.atInfo()
        .addKeyValue("courseId", courseId)
        .addKeyValue("studentId", e.getStudent().getId())
        .log("Обучение завершено");
    return mapper.enrollment(e);
  }

  /** Получаем страницу отзывов о доступном пользователю курсе. */
  @Override
  public PageDto<Api.ReviewView> reviews(long courseId, Pageable p) {
    var c = courses.findById(courseId).orElseThrow(ApiException::missing);
    access.browse(c);
    return PageDto.from(reviews.findByCourseId(courseId, p).map(mapper::review));
  }

  /** Получаем отдельный отзыв с проверкой доступности курса. */
  @Override
  public Api.ReviewView review(long id) {
    var r = reviews.findById(id).orElseThrow(ApiException::missing);
    access.browse(r.getCourse());
    return mapper.review(r);
  }

  /** Сохраняем один отзыв студента после завершения обучения на курсе. */
  @Override
  @Transactional
  public Api.ReviewView saveReview(long courseId, Api.ReviewInput input) {
    var c = courses.lock(courseId).orElseThrow(ApiException::missing);
    var e = access.enrollment(c);
    if (!e.getStatus().equals("COMPLETED"))
      throw ApiException.conflict("Отзыв можно оставить после завершения обучения");
    var r =
        reviews
            .findByCourseIdAndStudentId(courseId, e.getStudent().getId())
            .orElseGet(
                () -> {
                  var n = new CourseReview();
                  n.setCourse(c);
                  n.setStudent(e.getStudent());
                  n.setCreatedAt(clock.instant());
                  return n;
                });
    r.setRating(input.rating());
    r.setComment(input.comment());
    return mapper.review(reviews.saveAndFlush(r));
  }

  /** Удаляем собственный отзыв или разрешаем удаление администратору. */
  @Override
  @Transactional
  public void deleteReview(long id) {
    var r = reviews.findById(id).orElseThrow(ApiException::missing);
    courses.lock(r.getCourse().getId()).orElseThrow(ApiException::missing);
    var user = access.current();
    if (!user.getRole().equals("ADMIN") && !r.getStudent().getId().equals(user.getId()))
      throw new AccessDeniedException("Нельзя удалить чужой отзыв");
    reviews.delete(r);
  }
}
