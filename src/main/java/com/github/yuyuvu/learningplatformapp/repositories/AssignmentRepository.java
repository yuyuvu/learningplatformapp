package com.github.yuyuvu.learningplatformapp.repositories;

import com.github.yuyuvu.learningplatformapp.entities.Assignment;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Репозиторий для сохранения и получения заданий. */
public interface AssignmentRepository extends JpaRepository<Assignment, Long> {
  /** Получаем связанные с уроком записи в порядке идентификаторов. */
  List<Assignment> findByLessonIdOrderById(long id);

  /** Получаем задания курса вместе со связями, нужными для проверки завершения. */
  @Query(
      "select a from Assignment a join fetch a.lesson l join fetch l.module m where m.course.id=:id order by a.id")
  List<Assignment> courseAssignments(@Param("id") long id);
}
