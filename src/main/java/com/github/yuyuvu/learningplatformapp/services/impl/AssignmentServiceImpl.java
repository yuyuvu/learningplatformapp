package com.github.yuyuvu.learningplatformapp.services.impl;

import com.github.yuyuvu.learningplatformapp.controllers.Api;
import com.github.yuyuvu.learningplatformapp.entities.Assignment;
import com.github.yuyuvu.learningplatformapp.entities.Course;
import com.github.yuyuvu.learningplatformapp.entities.Enrollment;
import com.github.yuyuvu.learningplatformapp.entities.Submission;
import com.github.yuyuvu.learningplatformapp.repositories.AssignmentRepository;
import com.github.yuyuvu.learningplatformapp.repositories.CourseRepository;
import com.github.yuyuvu.learningplatformapp.repositories.EnrollmentRepository;
import com.github.yuyuvu.learningplatformapp.repositories.LessonRepository;
import com.github.yuyuvu.learningplatformapp.repositories.SubmissionRepository;
import com.github.yuyuvu.learningplatformapp.security.Access;
import com.github.yuyuvu.learningplatformapp.services.AssignmentService;
import com.github.yuyuvu.learningplatformapp.support.ApiException;
import com.github.yuyuvu.learningplatformapp.support.ApiMapper;
import com.github.yuyuvu.learningplatformapp.support.PageDto;
import java.time.Clock;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Сервис для заданий, приёма работ студентов и выставления оценок. */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class AssignmentServiceImpl implements AssignmentService {

  private final AssignmentRepository assignments;
  private final SubmissionRepository submissions;
  private final LessonRepository lessons;
  private final CourseRepository courses;
  private final Access access;
  private final ApiMapper mapper;
  private final Clock clock;

  /** Получаем задания урока для записанного студента или преподавателя. */
  @Override
  public List<Api.AssignmentView> assignments(long lessonId) {
    var l = lessons.findById(lessonId).orElseThrow(ApiException::missing);
    access.study(l.getModule().getCourse());
    return assignments.findByLessonIdOrderById(lessonId).stream().map(mapper::assignment).toList();
  }

  /** Получаем условие задания, срок сдачи и максимальный балл. */
  @Override
  public Api.AssignmentView assignment(long id) {
    var a = assignments.findById(id).orElseThrow(ApiException::missing);
    access.study(a.getLesson().getModule().getCourse());
    return mapper.assignment(a);
  }

  /** Создаём или изменяем задание до появления решений студентов. */
  @Override
  @Transactional
  public Api.AssignmentView saveAssignment(long lessonId, Long id, Api.AssignmentInput r) {
    var l = lessons.findById(lessonId).orElseThrow(ApiException::missing);
    var c = lock(l.getModule().getCourse());
    access.manage(c);
    if (!r.dueDate().isAfter(clock.instant()))
      throw ApiException.invalid("Срок сдачи должен быть в будущем");
    var a =
        id == null ? new Assignment() : assignments.findById(id).orElseThrow(ApiException::missing);
    if (id != null && !a.getLesson().getId().equals(lessonId)) throw ApiException.missing();
    if (id != null && submissions.existsByAssignmentId(id))
      throw ApiException.conflict("Нельзя менять задание после получения решений");
    a.setLesson(l);
    a.setTitle(r.title().strip());
    a.setDescription(r.description());
    a.setDueDate(r.dueDate());
    a.setMaxScore(r.maxScore());
    return mapper.assignment(assignments.saveAndFlush(a));
  }

  /** Удаляем задание, только если по нему ещё нет решений. */
  @Override
  @Transactional
  public void deleteAssignment(long id) {
    var a = assignments.findById(id).orElseThrow(ApiException::missing);
    access.manage(lock(a.getLesson().getModule().getCourse()));
    if (submissions.existsByAssignmentId(id))
      throw ApiException.conflict("Нельзя удалить задание с решениями");
    assignments.delete(a);
  }

  /** Проверяем запись на курс и срок сдачи, затем сохраняем единственное решение студента. */
  @Override
  @Transactional
  public Api.SubmissionView submit(long assignmentId, Api.WorkInput r) {
    var a = assignments.findById(assignmentId).orElseThrow(ApiException::missing);
    var e = access.active(lock(a.getLesson().getModule().getCourse()));
    checkDeadline(a);
    if (submissions
        .findByAssignmentIdAndStudentId(assignmentId, e.getStudent().getId())
        .isPresent()) throw ApiException.conflict("Решение этого задания уже отправлено");
    var s = new Submission();
    s.setAssignment(a);
    s.setStudent(e.getStudent());
    s.setContent(r.content());
    s.setSubmittedAt(clock.instant());
    submissions.saveAndFlush(s);
    log.atInfo()
        .addKeyValue("submissionId", s.getId())
        .addKeyValue("studentId", s.getStudent().getId())
        .log("Отправлено решение задания");
    return mapper.submission(s);
  }

  /** Разрешаем студенту исправить свою непроверенную работу до срока сдачи. */
  @Override
  @Transactional
  public Api.SubmissionView updateWork(long id, Api.WorkInput r) {
    var s = submissions.findById(id).orElseThrow(ApiException::missing);
    editable(s);
    s.setContent(r.content());
    s.setSubmittedAt(clock.instant());
    return mapper.submission(s);
  }

  /** Удаляем свою непроверенную работу, если срок сдачи ещё не истёк. */
  @Override
  @Transactional
  public void deleteWork(long id) {
    var s = submissions.findById(id).orElseThrow(ApiException::missing);
    editable(s);
    submissions.delete(s);
  }

  /** Проверяем владельца работы, срок сдачи и отсутствие оценки перед изменением. */
  private void editable(Submission s) {
    var e = access.active(lock(s.getAssignment().getLesson().getModule().getCourse()));
    if (!s.getStudent().getId().equals(e.getStudent().getId()))
      throw new AccessDeniedException("Нельзя изменить чужое решение");
    checkDeadline(s.getAssignment());
    if (s.getScore() != null) throw ApiException.conflict("Решение уже проверено");
  }

  /** Запрещаем отправку и исправление работы после наступления срока сдачи. */
  private void checkDeadline(Assignment a) {
    if (!clock.instant().isBefore(a.getDueDate()))
      throw ApiException.conflict("Срок сдачи задания истёк");
  }

  /** Получаем своё решение или работу студента курса, который ведёт преподаватель. */
  @Override
  public Api.SubmissionView work(long id) {
    var s = submissions.findById(id).orElseThrow(ApiException::missing);
    var user = access.current();
    if (user.getRole().equals("STUDENT")) {
      if (!s.getStudent().getId().equals(user.getId())) throw ApiException.missing();
      access.enrollment(s.getAssignment().getLesson().getModule().getCourse());
    } else access.manage(s.getAssignment().getLesson().getModule().getCourse());
    return mapper.submission(s);
  }

  /** Проверяем допустимый балл и сохраняем оценку с комментарием преподавателя. */
  @Override
  @Transactional
  public Api.SubmissionView grade(long id, Api.GradeInput r) {
    var s = submissions.findById(id).orElseThrow(ApiException::missing);
    var c = lock(s.getAssignment().getLesson().getModule().getCourse());
    access.manage(c);
    if (r.score() > s.getAssignment().getMaxScore())
      throw ApiException.invalid("Оценка превышает максимальный балл задания");
    var e = accessForStudent(c, s.getStudent().getId());
    if (e.getStatus().equals("COMPLETED"))
      throw ApiException.conflict("Нельзя менять оценку после завершения обучения");
    s.setScore(r.score());
    s.setFeedback(r.feedback());
    log.atInfo()
        .addKeyValue("submissionId", id)
        .addKeyValue("score", r.score())
        .log("Решение проверено");
    return mapper.submission(s);
  }

  private final EnrollmentRepository enrollments;

  /** Находим запись автора решения на соответствующий курс. */
  private Enrollment accessForStudent(Course course, long studentId) {
    return enrollments
        .findByCourseIdAndStudentId(course.getId(), studentId)
        .orElseThrow(ApiException::missing);
  }

  /** Получаем страницу работ текущего студента с выставленными оценками. */
  @Override
  public PageDto<Api.SubmissionView> myWorks(Pageable page) {
    var u = access.current();
    if (!u.getRole().equals("STUDENT"))
      throw new AccessDeniedException("Операция доступна студенту");
    return PageDto.from(submissions.findByStudentId(u.getId(), page).map(mapper::submission));
  }

  /** Получаем решения одного задания для проверки преподавателем курса. */
  @Override
  public PageDto<Api.SubmissionView> works(long assignmentId, Pageable page) {
    var a = assignments.findById(assignmentId).orElseThrow(ApiException::missing);
    access.manage(a.getLesson().getModule().getCourse());
    return PageDto.from(submissions.findByAssignmentId(assignmentId, page).map(mapper::submission));
  }

  /** Блокируем строку курса на время изменения связанных учебных данных. */
  private Course lock(Course course) {
    return courses.lock(course.getId()).orElseThrow(ApiException::missing);
  }
}
