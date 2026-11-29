package com.github.yuyuvu.learningplatformapp.services;

import com.github.yuyuvu.learningplatformapp.controllers.Api;
import com.github.yuyuvu.learningplatformapp.support.PageDto;
import java.util.List;
import org.springframework.data.domain.Pageable;

/** Сервис для заданий, приёма работ студентов и выставления оценок. */
public interface AssignmentService {
  /** Получаем задания урока для записанного студента или преподавателя. */
  List<Api.AssignmentView> assignments(long lessonId);

  /** Получаем условие задания, срок сдачи и максимальный балл. */
  Api.AssignmentView assignment(long id);

  /** Создаём или изменяем задание до появления решений студентов. */
  Api.AssignmentView saveAssignment(long lessonId, Long id, Api.AssignmentInput input);

  /** Удаляем задание, только если по нему ещё нет решений. */
  void deleteAssignment(long id);

  /** Проверяем запись на курс и срок сдачи, затем сохраняем единственное решение студента. */
  Api.SubmissionView submit(long assignmentId, Api.WorkInput input);

  /** Разрешаем студенту исправить свою непроверенную работу до срока сдачи. */
  Api.SubmissionView updateWork(long id, Api.WorkInput input);

  /** Удаляем свою непроверенную работу, если срок сдачи ещё не истёк. */
  void deleteWork(long id);

  /** Получаем своё решение или работу студента курса, который ведёт преподаватель. */
  Api.SubmissionView work(long id);

  /** Проверяем допустимый балл и сохраняем оценку с комментарием преподавателя. */
  Api.SubmissionView grade(long id, Api.GradeInput input);

  /** Получаем страницу работ текущего студента с выставленными оценками. */
  PageDto<Api.SubmissionView> myWorks(Pageable page);

  /** Получаем решения одного задания для проверки преподавателем курса. */
  PageDto<Api.SubmissionView> works(long assignmentId, Pageable page);
}
