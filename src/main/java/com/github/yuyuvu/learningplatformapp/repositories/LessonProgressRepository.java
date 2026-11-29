package com.github.yuyuvu.learningplatformapp.repositories;

import com.github.yuyuvu.learningplatformapp.entities.LessonProgress;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Репозиторий для сохранения и получения прогресса по урокам. */
public interface LessonProgressRepository extends JpaRepository<LessonProgress, Long> {
  /** Находим отметку студента об изучении конкретного урока. */
  Optional<LessonProgress> findByLessonIdAndStudentId(long lessonId, long studentId);

  /** Считаем изученные уроки студента в одном курсе. */
  @Query(
      "select count(p) from LessonProgress p where p.lesson.module.course.id=:courseId and p.student.id=:studentId")
  long countCompleted(@Param("courseId") long courseId, @Param("studentId") long studentId);
}
