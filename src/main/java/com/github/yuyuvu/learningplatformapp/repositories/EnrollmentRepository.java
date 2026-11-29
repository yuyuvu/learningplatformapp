package com.github.yuyuvu.learningplatformapp.repositories;

import com.github.yuyuvu.learningplatformapp.entities.Enrollment;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/** Репозиторий для сохранения и получения записей на обучение. */
public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {
  /** Находим запись конкретного студента в указанном курсе. */
  Optional<Enrollment> findByCourseIdAndStudentId(long courseId, long studentId);

  /** Проверяем наличие записей студентов перед удалением учебных данных. */
  boolean existsByCourseId(long courseId);

  /** Получаем страницу записей на обучение по студенту, загружая связи для ответа API. */
  @EntityGraph(attributePaths = {"course", "student"})
  Page<Enrollment> findByStudentId(long id, Pageable page);

  /** Получаем страницу записей на обучение по курсу, загружая связи для ответа API. */
  @EntityGraph(attributePaths = {"course", "student"})
  Page<Enrollment> findByCourseId(long id, Pageable page);
}
