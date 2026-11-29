package com.github.yuyuvu.learningplatformapp.repositories;

import com.github.yuyuvu.learningplatformapp.entities.Course;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Запросы для расчёта статистики без загрузки всех работ и результатов в память. */
public interface StatisticsRepository extends JpaRepository<Course, Long> {
  /** Считаем студентов, записанных на курс. */
  @Query("select count(e) from Enrollment e where e.course.id=:id")
  long students(@Param("id") long id);

  /** Считаем студентов, завершивших обучение на курсе. */
  @Query("select count(e) from Enrollment e where e.course.id=:id and e.status='COMPLETED'")
  long completed(@Param("id") long id);

  /** Считаем работы курса с выставленной оценкой. */
  @Query(
      "select count(s) from Submission s where s.assignment.lesson.module.course.id=:id and s.score is not null")
  long graded(@Param("id") long id);

  /** Рассчитываем среднюю оценку работ в процентах от максимального балла каждого задания. */
  @Query(
      "select avg(100.0*s.score/s.assignment.maxScore) from Submission s where s.assignment.lesson.module.course.id=:id and s.score is not null")
  Double averageAssignment(@Param("id") long id);

  /** Рассчитываем средний процент по сохранённым попыткам тестов курса. */
  @Query("select avg(s.score) from QuizSubmission s where s.quiz.module.course.id=:id")
  Double averageQuiz(@Param("id") long id);

  /** Считаем отзывы студентов о курсе. */
  @Query("select count(r) from CourseReview r where r.course.id=:id")
  long reviews(@Param("id") long id);

  /** Рассчитываем среднюю оценку курса по отзывам студентов. */
  @Query("select avg(r.rating) from CourseReview r where r.course.id=:id")
  Double rating(@Param("id") long id);
}
