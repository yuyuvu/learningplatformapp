package com.github.yuyuvu.learningplatformapp.repositories;

import com.github.yuyuvu.learningplatformapp.entities.QuizSubmission;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Репозиторий для сохранения и получения результатов тестов. */
public interface QuizSubmissionRepository extends JpaRepository<QuizSubmission, Long> {
  /** Находим сохранённую попытку прохождения теста студентом. */
  Optional<QuizSubmission> findByQuizIdAndStudentId(long quizId, long studentId);

  /** Проверяем наличие результатов перед изменением или удалением теста. */
  boolean existsByQuizId(long id);

  /** Получаем страницу результатов тестов по студенту, загружая связи для ответа API. */
  @EntityGraph(attributePaths = {"quiz", "student"})
  Page<QuizSubmission> findByStudentId(long id, Pageable page);

  /** Получаем страницу результатов тестов по тесту, загружая связи для ответа API. */
  @EntityGraph(attributePaths = {"quiz", "student"})
  Page<QuizSubmission> findByQuizId(long id, Pageable page);

  /** Считаем связанные с курсом учебные результаты. */
  @Query("select count(s) from QuizSubmission s where s.quiz.module.course.id=:id")
  long countForCourse(@Param("id") long id);
}
