package com.github.yuyuvu.learningplatformapp.repositories;

import com.github.yuyuvu.learningplatformapp.entities.Quiz;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Репозиторий для сохранения и получения тестов. */
public interface QuizRepository extends JpaRepository<Quiz, Long> {
  /** Находим тест, связанный с указанным модулем. */
  Optional<Quiz> findByModuleId(long id);

  /** Получаем тесты курса для проверки результатов обучения. */
  @Query("select q from Quiz q where q.module.course.id=:id")
  List<Quiz> courseQuizzes(@Param("id") long id);
}
