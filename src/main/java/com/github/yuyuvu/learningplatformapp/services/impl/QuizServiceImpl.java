package com.github.yuyuvu.learningplatformapp.services.impl;

import com.github.yuyuvu.learningplatformapp.controllers.Api;
import com.github.yuyuvu.learningplatformapp.entities.AnswerOption;
import com.github.yuyuvu.learningplatformapp.entities.Question;
import com.github.yuyuvu.learningplatformapp.entities.Quiz;
import com.github.yuyuvu.learningplatformapp.entities.QuizSubmission;
import com.github.yuyuvu.learningplatformapp.repositories.CourseModuleRepository;
import com.github.yuyuvu.learningplatformapp.repositories.CourseRepository;
import com.github.yuyuvu.learningplatformapp.repositories.QuestionRepository;
import com.github.yuyuvu.learningplatformapp.repositories.QuizRepository;
import com.github.yuyuvu.learningplatformapp.repositories.QuizSubmissionRepository;
import com.github.yuyuvu.learningplatformapp.security.Access;
import com.github.yuyuvu.learningplatformapp.services.QuizScoring;
import com.github.yuyuvu.learningplatformapp.services.QuizService;
import com.github.yuyuvu.learningplatformapp.support.ApiException;
import com.github.yuyuvu.learningplatformapp.support.ApiMapper;
import com.github.yuyuvu.learningplatformapp.support.PageDto;
import java.time.Clock;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Сервис для создания тестов, проверки ответов и получения результатов. */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class QuizServiceImpl implements QuizService {

  private final QuizRepository quizzes;
  private final QuestionRepository questions;
  private final QuizSubmissionRepository results;
  private final CourseModuleRepository modules;
  private final CourseRepository courses;
  private final Access access;
  private final ApiMapper mapper;
  private final Clock clock;
  private final QuizScoring scoring;

  /** Находим тест указанного модуля после проверки доступа к обучению. */
  @Override
  public Api.QuizView moduleQuiz(long moduleId) {
    var m = modules.findById(moduleId).orElseThrow(ApiException::missing);
    access.study(m.getCourse());
    return quiz(quizzes.findByModuleId(moduleId).orElseThrow(ApiException::missing).getId());
  }

  /** Получаем тест и скрываем правильные варианты в ответе студенту. */
  @Override
  public Api.QuizView quiz(long id) {
    var q = quizzes.findById(id).orElseThrow(ApiException::missing);
    access.study(q.getModule().getCourse());
    return view(q);
  }

  /**
   * Собираем вопросы с вариантами и передаём правильность ответа только преподавателю и
   * администратору.
   */
  private Api.QuizView view(Quiz q) {
    boolean author = !access.current().getRole().equals("STUDENT");
    return new Api.QuizView(
        q.getId(),
        q.getModule().getId(),
        q.getTitle(),
        q.getPassPercent(),
        questions.findByQuizIdOrderByOrderIndexAsc(q.getId()).stream()
            .map(
                question ->
                    new Api.QuestionView(
                        question.getId(),
                        question.getText(),
                        question.getType(),
                        question.getOptions().stream()
                            .sorted(java.util.Comparator.comparing(AnswerOption::getId))
                            .map(
                                o ->
                                    new Api.OptionView(
                                        o.getId(), o.getText(), author ? o.isCorrect() : null))
                            .toList()))
            .toList());
  }

  /** Сохраняем тест с вопросами и вариантами, пока у него нет результатов. */
  @Override
  @Transactional
  public Api.QuizView saveQuiz(long moduleId, Long id, Api.QuizInput input) {
    var m = modules.findById(moduleId).orElseThrow(ApiException::missing);
    var c = courses.lock(m.getCourse().getId()).orElseThrow(ApiException::missing);
    access.manage(c);
    var q = id == null ? new Quiz() : quizzes.findById(id).orElseThrow(ApiException::missing);
    if (id != null && !q.getModule().getId().equals(moduleId)) throw ApiException.missing();
    if (id != null && results.existsByQuizId(id))
      throw ApiException.conflict("Нельзя менять тест после получения результатов");
    if (id == null && quizzes.findByModuleId(moduleId).isPresent())
      throw ApiException.conflict("У модуля уже есть тест");
    q.setModule(m);
    m.setQuiz(q);
    q.setTitle(input.title().strip());
    q.setPassPercent(input.passPercent());
    q.getQuestions().clear();
    quizzes.saveAndFlush(q);
    int index = 0;
    for (var item : input.questions()) {
      long correct = item.options().stream().filter(Api.OptionInput::correct).count();
      if (correct == 0 || item.type().equals("SINGLE_CHOICE") && correct != 1)
        throw ApiException.invalid(
            "У вопроса должен быть правильный ответ, а при одиночном выборе ровно один");
      var question = new Question();
      question.setQuiz(q);
      question.setText(item.text());
      question.setType(item.type());
      question.setOrderIndex(++index);
      for (var o : item.options()) {
        var option = new AnswerOption();
        option.setQuestion(question);
        option.setText(o.text());
        option.setCorrect(o.correct());
        question.getOptions().add(option);
      }
      q.getQuestions().add(question);
    }
    quizzes.saveAndFlush(q);
    return view(q);
  }

  /** Удаляем тест, который ещё никто не проходил. */
  @Override
  @Transactional
  public void deleteQuiz(long id) {
    var q = quizzes.findById(id).orElseThrow(ApiException::missing);
    var c = courses.lock(q.getModule().getCourse().getId()).orElseThrow(ApiException::missing);
    access.manage(c);
    if (results.existsByQuizId(id))
      throw ApiException.conflict("Нельзя удалить тест с результатами");
    q.getModule().setQuiz(null);
    quizzes.delete(q);
    quizzes.flush();
  }

  /** Проверяем выбранные варианты, рассчитываем балл и сохраняем одну попытку студента. */
  @Override
  @Transactional
  public Api.QuizResult take(long id, Api.QuizAnswers r) {
    var q = quizzes.findById(id).orElseThrow(ApiException::missing);
    var c = courses.lock(q.getModule().getCourse().getId()).orElseThrow(ApiException::missing);
    var e = access.active(c);
    if (results.findByQuizIdAndStudentId(id, e.getStudent().getId()).isPresent())
      throw ApiException.conflict("Этот тест уже пройден");
    Map<Long, Set<Long>> expected = new java.util.LinkedHashMap<>();
    var items = questions.findByQuizIdOrderByOrderIndexAsc(id);
    for (var item : items) {
      expected.put(
          item.getId(),
          item.getOptions().stream()
              .filter(AnswerOption::isCorrect)
              .map(AnswerOption::getId)
              .collect(java.util.stream.Collectors.toSet()));
      var selected = r.answers().getOrDefault(item.getId(), Set.of());
      var allowed =
          item.getOptions().stream()
              .map(AnswerOption::getId)
              .collect(java.util.stream.Collectors.toSet());
      if (!allowed.containsAll(selected))
        throw ApiException.invalid("Выбран вариант ответа из другого вопроса");
      if (item.getType().equals("SINGLE_CHOICE") && selected.size() > 1)
        throw ApiException.invalid("Для этого вопроса можно выбрать только один ответ");
    }
    int score = scoring.score(expected, r.answers());
    var result = new QuizSubmission();
    result.setQuiz(q);
    result.setStudent(e.getStudent());
    result.setScore(score);
    result.setPassed(score >= q.getPassPercent());
    result.setTakenAt(clock.instant());
    results.saveAndFlush(result);
    log.atInfo()
        .addKeyValue("quizId", id)
        .addKeyValue("studentId", e.getStudent().getId())
        .addKeyValue("score", score)
        .log("Тест пройден");
    return mapper.result(result);
  }

  /** Получаем собственный результат или результат студента курса для преподавателя. */
  @Override
  public Api.QuizResult result(long id) {
    var r = results.findById(id).orElseThrow(ApiException::missing);
    var user = access.current();
    if (user.getRole().equals("STUDENT")) {
      if (!r.getStudent().getId().equals(user.getId())) throw ApiException.missing();
      access.enrollment(r.getQuiz().getModule().getCourse());
    } else access.manage(r.getQuiz().getModule().getCourse());
    return mapper.result(r);
  }

  /** Получаем страницу результатов текущего студента. */
  @Override
  public PageDto<Api.QuizResult> myResults(Pageable page) {
    var u = access.current();
    if (!u.getRole().equals("STUDENT"))
      throw new AccessDeniedException("Операция доступна студенту");
    return PageDto.from(results.findByStudentId(u.getId(), page).map(mapper::result));
  }

  /** Получаем результаты прохождения одного теста для преподавателя курса. */
  @Override
  public PageDto<Api.QuizResult> results(long quizId, Pageable page) {
    var q = quizzes.findById(quizId).orElseThrow(ApiException::missing);
    access.manage(q.getModule().getCourse());
    return PageDto.from(results.findByQuizId(quizId, page).map(mapper::result));
  }
}
