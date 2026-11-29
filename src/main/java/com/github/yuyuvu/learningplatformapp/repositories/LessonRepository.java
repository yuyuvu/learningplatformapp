package com.github.yuyuvu.learningplatformapp.repositories;

import com.github.yuyuvu.learningplatformapp.entities.Lesson;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Репозиторий для сохранения и получения уроков. */
public interface LessonRepository extends JpaRepository<Lesson, Long> {
  /** Получаем уроки одного модуля в порядке обучения. */
  List<Lesson> findByModuleIdOrderByOrderIndexAsc(long moduleId);

  /** Получаем уроки всего курса в порядке модулей и уроков. */
  @Query(
      "select l from Lesson l where l.module.course.id=:id order by l.module.orderIndex,l.orderIndex")
  List<Lesson> courseLessons(@Param("id") long id);
}
