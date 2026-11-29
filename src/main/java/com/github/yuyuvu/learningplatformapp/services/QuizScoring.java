package com.github.yuyuvu.learningplatformapp.services;

import java.util.Map;
import java.util.Set;

/** Подсчёт процента правильных ответов без доступа к базе данных. */
public interface QuizScoring {
  /** Сравниваем наборы выбранных и правильных вариантов и рассчитываем процент верных ответов. */
  int score(Map<Long, Set<Long>> expected, Map<Long, Set<Long>> selected);
}
