package com.github.yuyuvu.learningplatformapp.repositories;

import com.github.yuyuvu.learningplatformapp.entities.Question;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/** Репозиторий для сохранения и получения вопросов. */
public interface QuestionRepository extends JpaRepository<Question, Long> {
  /** Загружаем вопросы теста вместе с вариантами в порядке вопросов. */
  @EntityGraph(attributePaths = {"options"})
  List<Question> findByQuizIdOrderByOrderIndexAsc(long quizId);
}
