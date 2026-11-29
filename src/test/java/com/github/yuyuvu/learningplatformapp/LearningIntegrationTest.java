package com.github.yuyuvu.learningplatformapp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.github.yuyuvu.learningplatformapp.controllers.Api;
import com.github.yuyuvu.learningplatformapp.support.ApiException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;

/** Проверки основных учебных сценариев и ограничений на изменение результатов. */
class LearningIntegrationTest extends IntegrationSupport {
  /** Записываем студента, проверяем списки и отписку до начала работы. */
  @Test
  void enrollmentSupportsListsAndWithdrawal() {
    as(otherStudent);
    var e = learning.enroll(course.getId());
    assertThat(learning.myCourses(PageRequest.of(0, 10)).content())
        .extracting(Api.EnrollmentView::id)
        .contains(e.id());
    as(teacher);
    assertThat(learning.students(course.getId(), PageRequest.of(0, 10)).totalElements())
        .isEqualTo(2);
    as(otherStudent);
    learning.withdraw(course.getId());
    assertThat(learning.myCourses(PageRequest.of(0, 10)).totalElements()).isZero();
  }

  /** Проверяем отказ при повторной записи на тот же курс. */
  @Test
  void duplicateEnrollmentIsRejected() {
    as(student);
    assertThatThrownBy(() -> learning.enroll(course.getId()))
        .isInstanceOf(ApiException.class)
        .hasMessageContaining("уже записаны");
  }

  /** Отправляем и исправляем работу, оцениваем её и проверяем запрет изменения после оценки. */
  @Test
  void fullAssignmentLifecycle() {
    var a = assignment();
    as(student);
    var work = assignments.submit(a.id(), new Api.WorkInput("SELECT title FROM books"));
    assertThatThrownBy(() -> assignments.submit(a.id(), new Api.WorkInput("Другой запрос")))
        .isInstanceOf(ApiException.class)
        .hasMessageContaining("уже отправлено");
    assignments.updateWork(work.id(), new Api.WorkInput("SELECT title FROM books ORDER BY title"));
    as(teacher);
    var checked = assignments.grade(work.id(), new Api.GradeInput(18, "Корректный запрос"));
    assertThat(checked.score()).isEqualTo(18);
    as(student);
    assertThat(assignments.myWorks(PageRequest.of(0, 10)).content())
        .extracting(Api.SubmissionView::score)
        .contains(18);
    assertThatThrownBy(() -> assignments.updateWork(work.id(), new Api.WorkInput("Изменение")))
        .isInstanceOf(ApiException.class)
        .hasMessageContaining("проверено");
  }

  /** Проверяем удаление своего непроверенного решения. */
  @Test
  void ungradedWorkCanBeDeleted() {
    var a = assignment();
    as(student);
    var s = assignments.submit(a.id(), new Api.WorkInput("Ответ"));
    assignments.deleteWork(s.id());
    em.flush();
    assertThat(assignments.myWorks(PageRequest.of(0, 10)).content()).isEmpty();
  }

  /** Проверяем запрет оценки выше максимального балла задания. */
  @Test
  void gradeCannotExceedMaximum() {
    var a = assignment();
    as(student);
    var s = assignments.submit(a.id(), new Api.WorkInput("Ответ"));
    as(teacher);
    assertThatThrownBy(() -> assignments.grade(s.id(), new Api.GradeInput(21, "Комментарий")))
        .isInstanceOf(ApiException.class)
        .hasMessageContaining("максимальный");
  }

  /** Проверяем отказ после наступления срока сдачи. */
  @Test
  void deadlinePreventsSubmission() {
    var a = assignment();
    em.find(com.github.yuyuvu.learningplatformapp.entities.Assignment.class, a.id())
        .setDueDate(Instant.now().minusSeconds(1));
    as(student);
    assertThatThrownBy(() -> assignments.submit(a.id(), new Api.WorkInput("Ответ")))
        .isInstanceOf(ApiException.class)
        .hasMessageContaining("истёк");
  }

  /** Проверяем скрытие правильных ответов, подсчёт балла и запрет второй попытки. */
  @Test
  void quizScoresOnServerAndHidesCorrectOptions() {
    var q = quiz();
    var answers = correct(q);
    as(student);
    assertThat(quizzes.quiz(q.id()).questions())
        .allSatisfy(
            question ->
                assertThat(question.options()).allSatisfy(o -> assertThat(o.correct()).isNull()));
    var result = quizzes.take(q.id(), new Api.QuizAnswers(answers));
    assertThat(result.score()).isEqualTo(100);
    assertThat(result.passed()).isTrue();
    assertThatThrownBy(() -> quizzes.take(q.id(), new Api.QuizAnswers(answers)))
        .isInstanceOf(ApiException.class)
        .hasMessageContaining("уже пройден");
  }

  /** Передаём вариант от другого вопроса и проверяем отказ. */
  @Test
  void quizRejectsOptionFromAnotherQuestion() {
    var q = quiz();
    as(student);
    assertThatThrownBy(
            () ->
                quizzes.take(
                    q.id(),
                    new Api.QuizAnswers(
                        Map.of(
                            q.questions().getFirst().id(),
                            Set.of(q.questions().get(1).options().getFirst().id())))))
        .isInstanceOf(ApiException.class)
        .hasMessageContaining("другого вопроса");
  }

  /** Проверяем ограничение одного варианта для одиночного выбора. */
  @Test
  void quizRejectsMultipleAnswersForSingleChoice() {
    var q = quiz();
    var first = q.questions().getFirst();
    as(student);
    assertThatThrownBy(
            () ->
                quizzes.take(
                    q.id(),
                    new Api.QuizAnswers(
                        Map.of(
                            first.id(),
                            first.options().stream()
                                .map(Api.OptionView::id)
                                .collect(java.util.stream.Collectors.toSet())))))
        .isInstanceOf(ApiException.class)
        .hasMessageContaining("только один");
  }

  /** Проверяем запрет удаления теста с сохранённым результатом. */
  @Test
  void attemptedQuizCannotBeRewrittenOrDeleted() {
    var q = quiz();
    as(student);
    quizzes.take(q.id(), new Api.QuizAnswers(correct(q)));
    as(teacher);
    assertThatThrownBy(() -> quizzes.deleteQuiz(q.id()))
        .isInstanceOf(ApiException.class)
        .hasMessageContaining("результатами");
  }

  /** Заменяем вопросы неиспользованного теста и затем удаляем его. */
  @Test
  void unusedQuizCanBeRewrittenWithNewQuestions() {
    var q = quiz();
    var updated =
        quizzes.saveQuiz(
            module.getId(),
            q.id(),
            new Api.QuizInput(
                "Другой тест",
                70,
                List.of(
                    new Api.QuestionInput(
                        "Вопрос",
                        "SINGLE_CHOICE",
                        List.of(
                            new Api.OptionInput("Да", true), new Api.OptionInput("Нет", false))))));
    assertThat(updated.questions()).hasSize(1);
    quizzes.deleteQuiz(q.id());
    em.flush();
    assertThatThrownBy(() -> quizzes.quiz(q.id())).isInstanceOf(ApiException.class);
  }

  /** Проходим полный учебный сценарий до завершения, отзыва и проверки статистики. */
  @Test
  void progressCompletionReviewsAndStatistics() {
    var a = assignment();
    var q = quiz();
    as(student);
    var work = assignments.submit(a.id(), new Api.WorkInput("Ответ"));
    quizzes.take(q.id(), new Api.QuizAnswers(correct(q)));
    assertThatThrownBy(() -> learning.completeCourse(course.getId()))
        .isInstanceOf(ApiException.class)
        .hasMessageContaining("уроки");
    learning.completeLesson(lesson.getId());
    learning.completeLesson(lesson.getId());
    assertThat(learning.progress(course.getId()).completedLessons()).isEqualTo(1);
    as(teacher);
    assignments.grade(work.id(), new Api.GradeInput(20, "Всё выполнено"));
    as(student);
    assertThat(learning.completeCourse(course.getId()).status()).isEqualTo("COMPLETED");
    var review = learning.saveReview(course.getId(), new Api.ReviewInput(4, "Понятный курс"));
    learning.saveReview(course.getId(), new Api.ReviewInput(5, "Понятный и полезный курс"));
    assertThat(learning.reviews(course.getId(), PageRequest.of(0, 10)).totalElements())
        .isEqualTo(1);
    as(teacher);
    var report = statistics.course(course.getId());
    assertThat(report.completedStudents()).isEqualTo(1);
    assertThat(report.averageAssignmentScore()).isEqualTo(100.0);
    assertThat(report.averageQuizScore()).isEqualTo(100.0);
    assertThat(report.averageRating()).isEqualTo(5.0);
    as(student);
    learning.deleteReview(review.id());
  }

  /** Проверяем ограничения отзыва и отписки, затем снимаем отметку изучения. */
  @Test
  void incompleteStudentCannotReviewOrWithdrawAfterProgress() {
    as(student);
    assertThatThrownBy(
            () -> learning.saveReview(course.getId(), new Api.ReviewInput(3, "Комментарий")))
        .isInstanceOf(ApiException.class);
    learning.completeLesson(lesson.getId());
    assertThatThrownBy(() -> learning.withdraw(course.getId())).isInstanceOf(ApiException.class);
    learning.resetLesson(lesson.getId());
    assertThat(learning.progress(course.getId()).completedLessons()).isZero();
  }
}
