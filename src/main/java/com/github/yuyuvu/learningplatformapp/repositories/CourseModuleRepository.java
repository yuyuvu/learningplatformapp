package com.github.yuyuvu.learningplatformapp.repositories;

import com.github.yuyuvu.learningplatformapp.entities.CourseModule;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/** Репозиторий для сохранения и получения модулей. */
public interface CourseModuleRepository extends JpaRepository<CourseModule, Long> {
  /** Получаем модули одного курса в порядке обучения. */
  @EntityGraph(attributePaths = {"course"})
  List<CourseModule> findByCourseIdOrderByOrderIndexAsc(long courseId);
}
