package com.github.yuyuvu.learningplatformapp.controllers;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Объекты запросов и ответов API, отделённые от сущностей базы данных. */
public final class Api {
  private Api() {}

  /** Данные для входа в аккаунт. */
  public record Login(
      @NotBlank(message = "Укажите email") @Email(message = "Некорректный email") String email,
      @NotBlank(message = "Укажите пароль") @Size(max = 72, message = "Пароль слишком длинный")
          String password) {}

  /** Данные для регистрации студента. */
  public record Register(
      @NotBlank(message = "Укажите имя") @Size(max = 100, message = "Имя слишком длинное")
          String name,
      @NotBlank(message = "Укажите email")
          @Email(message = "Некорректный email")
          @Size(max = 180, message = "Email слишком длинный")
          String email,
      @Size(min = 8, max = 72, message = "Пароль должен содержать от 8 до 72 символов")
          @NotNull(message = "Укажите пароль")
          String password) {}

  /** Данные учётной записи для создания или изменения администратором. */
  public record UserInput(
      @NotBlank(message = "Укажите имя") @Size(max = 100, message = "Имя слишком длинное")
          String name,
      @NotBlank(message = "Укажите email")
          @Email(message = "Некорректный email")
          @Size(max = 180, message = "Email слишком длинный")
          String email,
      @Pattern(regexp = "STUDENT|TEACHER|ADMIN", message = "Неизвестная роль")
          @NotNull(message = "Укажите роль")
          String role,
      @Size(min = 8, max = 72, message = "Пароль должен содержать от 8 до 72 символов")
          String password) {}

  /** Учётная запись без хеша пароля. */
  public record UserView(Long id, String name, String email, String role, boolean active) {}

  /** Данные токена доступа. */
  public record Token(String accessToken, String tokenType, long expiresIn) {}

  /** Биография и ссылка на аватар для собственного профиля. */
  public record ProfileInput(
      @Size(max = 2000, message = "Описание слишком длинное") String bio,
      @Size(max = 1000, message = "Ссылка слишком длинная") String avatarUrl) {}

  /** Дополнительные сведения из профиля пользователя. */
  public record ProfileView(Long id, String bio, String avatarUrl) {}

  /** Название категории или тега. */
  public record NameInput(
      @NotBlank(message = "Укажите название") @Size(max = 60, message = "Название слишком длинное")
          String name) {}

  /** Идентификатор и название записи справочника. */
  public record NamedView(Long id, String name) {}

  /** Данные курса с преподавателем, категорией и тегами. */
  public record CourseInput(
      @NotBlank(message = "Укажите название курса")
          @Size(max = 180, message = "Название слишком длинное")
          String title,
      @NotBlank(message = "Укажите описание")
          @Size(max = 5000, message = "Описание слишком длинное")
          String description,
      @NotNull(message = "Укажите категорию") @Positive(message = "Некорректный id")
          Long categoryId,
      @NotNull(message = "Укажите преподавателя") @Positive(message = "Некорректный id")
          Long teacherId,
      @NotNull(message = "Передайте список тегов") @Size(max = 20, message = "Слишком много тегов")
          Set<
                  @NotNull(message = "Идентификатор не может быть пустым")
                  @Positive(message = "Некорректный id тега") Long>
              tagIds,
      boolean published) {}

  /** Основные сведения о курсе для каталога. */
  public record CourseView(
      Long id,
      String title,
      String description,
      Long teacherId,
      String teacherName,
      Long categoryId,
      String categoryName,
      boolean published) {}

  /** Данные курса с модулями и тегами. */
  public record CourseDetails(CourseView course, List<NamedView> tags, List<ModuleView> modules) {}

  /** Название и порядковый номер модуля. */
  public record ModuleInput(
      @NotBlank(message = "Укажите название модуля")
          @Size(max = 180, message = "Название слишком длинное")
          String title,
      @Min(value = 1, message = "Порядковый номер должен быть положительным") int orderIndex) {}

  /** Сведения о модуле и его принадлежности курсу. */
  public record ModuleView(Long id, Long courseId, String title, int orderIndex) {}

  /** Текст урока и его положение в модуле. */
  public record LessonInput(
      @NotBlank(message = "Укажите название урока")
          @Size(max = 180, message = "Название слишком длинное")
          String title,
      @NotBlank(message = "Укажите текст урока")
          @Size(max = 10000, message = "Текст слишком длинный")
          String content,
      @Min(value = 1, message = "Порядковый номер должен быть положительным") int orderIndex) {}

  /** Данные урока для изучения студентом. */
  public record LessonView(Long id, Long moduleId, String title, String content, int orderIndex) {}

  /** Название и ссылка на дополнительный материал. */
  public record LinkInput(
      @NotBlank(message = "Укажите название") @Size(max = 180, message = "Название слишком длинное")
          String title,
      @NotBlank(message = "Укажите ссылку")
          @Size(max = 1000, message = "Ссылка слишком длинная")
          @Pattern(regexp = "https?://[^\\s]+", message = "Укажите ссылку HTTP или HTTPS")
          String url) {}

  /** Материал, относящийся к одному уроку. */
  public record MaterialView(Long id, Long lessonId, String title, String url) {}

  /** Время проведения занятия и ссылка на встречу. */
  public record ScheduleInput(
      @NotNull(message = "Укажите начало занятия") Instant startsAt,
      @NotNull(message = "Укажите конец занятия") Instant endsAt,
      @NotBlank(message = "Укажите ссылку на занятие")
          @Size(max = 1000, message = "Ссылка слишком длинная")
          @Pattern(regexp = "https?://[^\\s]+", message = "Укажите ссылку HTTP или HTTPS")
          String meetingUrl) {}

  /** Сведения о занятии из расписания урока. */
  public record ScheduleView(
      Long id, Long lessonId, Instant startsAt, Instant endsAt, String meetingUrl) {}

  /** Запись студента на курс с датой и состоянием обучения. */
  public record EnrollmentView(
      Long id, Long courseId, Long studentId, String status, Instant enrolledAt) {}

  /** Условие задания, срок сдачи и максимальный балл. */
  public record AssignmentInput(
      @NotBlank(message = "Укажите название задания")
          @Size(max = 180, message = "Название слишком длинное")
          String title,
      @NotBlank(message = "Укажите условие") @Size(max = 5000, message = "Условие слишком длинное")
          String description,
      @NotNull(message = "Укажите срок сдачи") Instant dueDate,
      @Min(value = 1, message = "Максимальный балл должен быть положительным")
          @Max(value = 1000, message = "Максимальный балл не более 1000")
          int maxScore) {}

  /** Задание урока для просмотра и выполнения. */
  public record AssignmentView(
      Long id, Long lessonId, String title, String description, Instant dueDate, int maxScore) {}

  /** Текст решения, отправляемого студентом. */
  public record WorkInput(
      @NotBlank(message = "Укажите текст решения")
          @Size(max = 10000, message = "Решение слишком длинное")
          String content) {}

  /** Балл и комментарий преподавателя к решению. */
  public record GradeInput(
      @NotNull(message = "Укажите оценку")
          @Min(value = 0, message = "Оценка не может быть отрицательной")
          Integer score,
      @NotBlank(message = "Укажите комментарий к оценке")
          @Size(max = 2000, message = "Комментарий слишком длинный")
          String feedback) {}

  /** Работа студента вместе с результатом проверки. */
  public record SubmissionView(
      Long id,
      Long assignmentId,
      Long studentId,
      String content,
      Instant submittedAt,
      Integer score,
      String feedback) {}

  /** Вариант ответа с признаком правильности для создания теста. */
  public record OptionInput(
      @NotBlank(message = "Укажите текст ответа")
          @Size(max = 1000, message = "Ответ слишком длинный")
          String text,
      boolean correct) {}

  /** Вопрос с типом выбора и вариантами ответа. */
  public record QuestionInput(
      @NotBlank(message = "Укажите вопрос") @Size(max = 2000, message = "Вопрос слишком длинный")
          String text,
      @Pattern(regexp = "SINGLE_CHOICE|MULTIPLE_CHOICE", message = "Неизвестный тип вопроса")
          @NotNull(message = "Укажите тип вопроса")
          String type,
      @NotNull(message = "Укажите варианты ответа")
          @Size(min = 2, max = 10, message = "Необходимо от 2 до 10 вариантов")
          List<@NotNull(message = "Вариант не может быть пустым") @Valid OptionInput> options) {}

  /** Тест модуля с вопросами и проходным процентом. */
  public record QuizInput(
      @NotBlank(message = "Укажите название теста")
          @Size(max = 180, message = "Название слишком длинное")
          String title,
      @Min(value = 1, message = "Порог должен быть от 1 до 100")
          @Max(value = 100, message = "Порог должен быть от 1 до 100")
          int passPercent,
      @NotNull(message = "Укажите вопросы")
          @Size(min = 1, max = 50, message = "Необходимо от 1 до 50 вопросов")
          List<@NotNull(message = "Вопрос не может быть пустым") @Valid QuestionInput> questions) {}

  /** Вариант ответа, правильность которого скрыта от студента. */
  public record OptionView(
      Long id,
      String text,
      @Schema(
              nullable = true,
              description =
                  "Признак правильности доступен только преподавателю курса и администратору")
          Boolean correct) {}

  /** Вопрос с доступными вариантами выбора. */
  public record QuestionView(Long id, String text, String type, List<OptionView> options) {}

  /** Тест с вопросами для прохождения или редактирования. */
  public record QuizView(
      Long id, Long moduleId, String title, int passPercent, List<QuestionView> questions) {}

  /** Данные ответов студента на вопросы теста. */
  public record QuizAnswers(
      @NotNull(message = "Укажите ответы") @Size(max = 50, message = "Слишком много ответов")
          Map<
                  @Positive(message = "Некорректный id вопроса") Long,
                  @NotNull(message = "Ответ не может быть пустым")
                      @Size(max = 10, message = "Слишком много вариантов") Set<
                      @Positive(message = "Некорректный id варианта") Long>>
              answers) {}

  /** Сохранённый результат прохождения теста. */
  public record QuizResult(
      Long id, Long quizId, Long studentId, int score, boolean passed, Instant takenAt) {}

  /** Оценка курса и текст отзыва студента. */
  public record ReviewInput(
      @Min(value = 1, message = "Оценка должна быть от 1 до 5")
          @Max(value = 5, message = "Оценка должна быть от 1 до 5")
          int rating,
      @NotBlank(message = "Укажите текст отзыва")
          @Size(max = 2000, message = "Отзыв слишком длинный")
          String comment) {}

  /** Отзыв студента, завершившего курс. */
  public record ReviewView(
      Long id, Long studentId, int rating, String comment, Instant createdAt) {}

  /** Количество изученных уроков и состояние завершения курса. */
  public record ProgressView(
      long courseId, long studentId, long completedLessons, long totalLessons, boolean completed) {}

  /** Общие показатели обучения и оценок в одном курсе. */
  public record CourseStats(
      long courseId,
      long students,
      long completedStudents,
      long submissions,
      long gradedSubmissions,
      Double averageAssignmentScore,
      long quizAttempts,
      Double averageQuizScore,
      long reviews,
      Double averageRating) {}
}
