package com.github.yuyuvu.learningplatformapp.services;

import com.github.yuyuvu.learningplatformapp.controllers.Api;
import com.github.yuyuvu.learningplatformapp.support.PageDto;
import org.springframework.data.domain.Pageable;

/** Сервис для создания тестов, проверки ответов и получения результатов. */
public interface QuizService {
  /** Получаем тест и скрываем правильные варианты в ответе студенту. */
  Api.QuizView quiz(long id);

  /** Находим тест указанного модуля после проверки доступа к обучению. */
  Api.QuizView moduleQuiz(long moduleId);

  /** Сохраняем тест с вопросами и вариантами, пока у него нет результатов. */
  Api.QuizView saveQuiz(long moduleId, Long id, Api.QuizInput input);

  /** Удаляем тест, который ещё никто не проходил. */
  void deleteQuiz(long id);

  /** Проверяем выбранные варианты, рассчитываем балл и сохраняем одну попытку студента. */
  Api.QuizResult take(long id, Api.QuizAnswers input);

  /** Получаем собственный результат или результат студента курса для преподавателя. */
  Api.QuizResult result(long id);

  /** Получаем страницу результатов текущего студента. */
  PageDto<Api.QuizResult> myResults(Pageable page);

  /** Получаем результаты прохождения одного теста для преподавателя курса. */
  PageDto<Api.QuizResult> results(long quizId, Pageable page);
}
