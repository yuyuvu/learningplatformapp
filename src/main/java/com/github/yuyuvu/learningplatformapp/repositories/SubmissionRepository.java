package com.github.yuyuvu.learningplatformapp.repositories;

import com.github.yuyuvu.learningplatformapp.entities.Submission;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Репозиторий для сохранения и получения решений заданий. */
public interface SubmissionRepository extends JpaRepository<Submission, Long> {
  /** Находим единственную работу студента по указанному заданию. */
  Optional<Submission> findByAssignmentIdAndStudentId(long assignmentId, long studentId);

  /** Проверяем, есть ли решения по заданию. */
  boolean existsByAssignmentId(long id);

  /** Получаем страницу решений заданий по студенту, загружая связи для ответа API. */
  @EntityGraph(attributePaths = {"assignment", "student"})
  Page<Submission> findByStudentId(long id, Pageable page);

  /** Получаем страницу решений заданий по заданию, загружая связи для ответа API. */
  @EntityGraph(attributePaths = {"assignment", "student"})
  Page<Submission> findByAssignmentId(long id, Pageable page);

  /** Считаем связанные с курсом учебные результаты. */
  @Query("select count(s) from Submission s where s.assignment.lesson.module.course.id=:id")
  long countForCourse(@Param("id") long id);
}
