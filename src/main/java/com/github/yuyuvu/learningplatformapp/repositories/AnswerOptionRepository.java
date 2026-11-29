package com.github.yuyuvu.learningplatformapp.repositories;

import com.github.yuyuvu.learningplatformapp.entities.AnswerOption;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** Репозиторий для сохранения и получения вариантов ответа. */
public interface AnswerOptionRepository extends JpaRepository<AnswerOption, Long> {
  /** Получаем варианты одного вопроса в порядке идентификаторов. */
  List<AnswerOption> findByQuestionIdOrderById(long questionId);
}
