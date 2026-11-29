package com.github.yuyuvu.learningplatformapp.services.impl;

import com.github.yuyuvu.learningplatformapp.controllers.Api;
import com.github.yuyuvu.learningplatformapp.repositories.CourseRepository;
import com.github.yuyuvu.learningplatformapp.repositories.QuizSubmissionRepository;
import com.github.yuyuvu.learningplatformapp.repositories.StatisticsRepository;
import com.github.yuyuvu.learningplatformapp.repositories.SubmissionRepository;
import com.github.yuyuvu.learningplatformapp.security.Access;
import com.github.yuyuvu.learningplatformapp.services.StatisticsService;
import com.github.yuyuvu.learningplatformapp.support.ApiException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Сервис для получения статистики обучения по одному курсу. */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class StatisticsServiceImpl implements StatisticsService {

  private final CourseRepository courses;
  private final SubmissionRepository submissions;
  private final QuizSubmissionRepository results;
  private final StatisticsRepository statistics;
  private final Access access;

  /** Получаем агрегированную статистику курса после проверки преподавателя. */
  @Override
  public Api.CourseStats course(long id) {
    var c = courses.findById(id).orElseThrow(ApiException::missing);
    access.manage(c);
    return new Api.CourseStats(
        id,
        statistics.students(id),
        statistics.completed(id),
        submissions.countForCourse(id),
        statistics.graded(id),
        statistics.averageAssignment(id),
        results.countForCourse(id),
        statistics.averageQuiz(id),
        statistics.reviews(id),
        statistics.rating(id));
  }
}
