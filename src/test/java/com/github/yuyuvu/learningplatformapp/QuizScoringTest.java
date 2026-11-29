package com.github.yuyuvu.learningplatformapp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.github.yuyuvu.learningplatformapp.services.impl.QuizScoringImpl;
import com.github.yuyuvu.learningplatformapp.support.ApiException;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Проверки подсчёта баллов в тестах. */
class QuizScoringTest {
  private final QuizScoringImpl scoring = new QuizScoringImpl();

  /** Проверяем полный балл при точном выборе всех правильных вариантов. */
  @Test
  void allCorrectGiveHundredPercent() {
    var expected = Map.of(1L, Set.of(3L), 2L, Set.of(5L, 6L));
    assertThat(scoring.score(expected, expected)).isEqualTo(100);
  }

  /** Проверяем, что пропущенный вопрос уменьшает итоговый процент. */
  @Test
  void missingAnswerGivesZeroForQuestion() {
    assertThat(scoring.score(Map.of(1L, Set.of(3L), 2L, Set.of(5L)), Map.of(1L, Set.of(3L))))
        .isEqualTo(50);
  }

  /** Проверяем, что часть правильных вариантов не засчитывается как решённый вопрос. */
  @Test
  void partialMultipleChoiceIsIncorrect() {
    assertThat(scoring.score(Map.of(1L, Set.of(3L, 4L)), Map.of(1L, Set.of(3L)))).isZero();
  }

  /** Проверяем проставление нуля баллов за вопрос при выборе лишнего варианта ответа. */
  @Test
  void extraAnswerIsIncorrect() {
    assertThat(scoring.score(Map.of(1L, Set.of(3L)), Map.of(1L, Set.of(3L, 4L)))).isZero();
  }

  /** Проверяем округление дробного процента вниз. */
  @Test
  void resultRoundsDown() {
    assertThat(
            scoring.score(
                Map.of(1L, Set.of(3L), 2L, Set.of(5L), 3L, Set.of(7L)), Map.of(1L, Set.of(3L))))
        .isEqualTo(33);
  }

  /** Проверяем отказ при ответе на вопрос из другого теста. */
  @Test
  void foreignQuestionIsRejected() {
    assertThatThrownBy(() -> scoring.score(Map.of(1L, Set.of(3L)), Map.of(2L, Set.of(5L))))
        .isInstanceOf(ApiException.class);
  }

  /** Проверяем, что тест без вопросов не считается валидным. */
  @Test
  void emptyQuizIsRejected() {
    assertThatThrownBy(() -> scoring.score(Map.of(), Map.of())).isInstanceOf(ApiException.class);
  }
}
