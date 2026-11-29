package com.github.yuyuvu.learningplatformapp.services.impl;

import com.github.yuyuvu.learningplatformapp.services.QuizScoring;
import com.github.yuyuvu.learningplatformapp.support.ApiException;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;

/** Считаем вопрос решённым, только если выбраны все верные варианты без лишних ответов. */
@Service
public class QuizScoringImpl implements QuizScoring {
  /**
   * Каждый вопрос имеет одинаковый вес. Пропущенный ответ даёт ноль, итоговый процент округляется
   * вниз.
   */
  @Override
  public int score(Map<Long, Set<Long>> expected, Map<Long, Set<Long>> selected) {
    if (expected.isEmpty()) throw ApiException.conflict("В тесте нет вопросов");
    if (!expected.keySet().containsAll(selected.keySet()))
      throw ApiException.invalid("В ответах есть вопрос из другого теста");
    long correct =
        expected.entrySet().stream()
            .filter(e -> e.getValue().equals(selected.get(e.getKey())))
            .count();
    return (int) (correct * 100 / expected.size());
  }
}
