package com.github.yuyuvu.learningplatformapp.config;

import com.github.yuyuvu.learningplatformapp.entities.AnswerOption;
import com.github.yuyuvu.learningplatformapp.entities.Assignment;
import com.github.yuyuvu.learningplatformapp.entities.Category;
import com.github.yuyuvu.learningplatformapp.entities.Course;
import com.github.yuyuvu.learningplatformapp.entities.CourseModule;
import com.github.yuyuvu.learningplatformapp.entities.CourseReview;
import com.github.yuyuvu.learningplatformapp.entities.Enrollment;
import com.github.yuyuvu.learningplatformapp.entities.Lesson;
import com.github.yuyuvu.learningplatformapp.entities.LessonMaterial;
import com.github.yuyuvu.learningplatformapp.entities.LessonProgress;
import com.github.yuyuvu.learningplatformapp.entities.LessonSchedule;
import com.github.yuyuvu.learningplatformapp.entities.Profile;
import com.github.yuyuvu.learningplatformapp.entities.Question;
import com.github.yuyuvu.learningplatformapp.entities.Quiz;
import com.github.yuyuvu.learningplatformapp.entities.QuizSubmission;
import com.github.yuyuvu.learningplatformapp.entities.Submission;
import com.github.yuyuvu.learningplatformapp.entities.Tag;
import com.github.yuyuvu.learningplatformapp.entities.User;
import com.github.yuyuvu.learningplatformapp.repositories.AssignmentRepository;
import com.github.yuyuvu.learningplatformapp.repositories.CategoryRepository;
import com.github.yuyuvu.learningplatformapp.repositories.CourseModuleRepository;
import com.github.yuyuvu.learningplatformapp.repositories.CourseRepository;
import com.github.yuyuvu.learningplatformapp.repositories.CourseReviewRepository;
import com.github.yuyuvu.learningplatformapp.repositories.EnrollmentRepository;
import com.github.yuyuvu.learningplatformapp.repositories.LessonMaterialRepository;
import com.github.yuyuvu.learningplatformapp.repositories.LessonProgressRepository;
import com.github.yuyuvu.learningplatformapp.repositories.LessonRepository;
import com.github.yuyuvu.learningplatformapp.repositories.LessonScheduleRepository;
import com.github.yuyuvu.learningplatformapp.repositories.ProfileRepository;
import com.github.yuyuvu.learningplatformapp.repositories.QuizRepository;
import com.github.yuyuvu.learningplatformapp.repositories.QuizSubmissionRepository;
import com.github.yuyuvu.learningplatformapp.repositories.SubmissionRepository;
import com.github.yuyuvu.learningplatformapp.repositories.TagRepository;
import com.github.yuyuvu.learningplatformapp.repositories.UserRepository;
import java.time.Clock;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Набор данных для возможности проверки работы приложения сразу после первого запуска. */
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.demo.enabled", havingValue = "true")
public class DemoData implements ApplicationRunner {
  private final UserRepository users;
  private final ProfileRepository profiles;
  private final CategoryRepository categories;
  private final TagRepository tags;
  private final CourseRepository courses;
  private final CourseModuleRepository modules;
  private final LessonRepository lessons;
  private final EnrollmentRepository enrollments;
  private final AssignmentRepository assignments;
  private final SubmissionRepository submissions;
  private final QuizRepository quizzes;
  private final QuizSubmissionRepository results;
  private final LessonMaterialRepository materials;
  private final LessonScheduleRepository schedules;
  private final LessonProgressRepository progress;
  private final CourseReviewRepository reviews;
  private final PasswordEncoder passwords;
  private final Clock clock;

  /** Загружаем данные только в пустую базу и сохраняем их одной транзакцией. */
  @Override
  @Transactional
  public void run(ApplicationArguments args) {
    if (users.count() != 0) return;
    var admin = user("Администратор", "admin@learning.local", "adminpassword", "ADMIN");
    var teacher = user("Артур Степанов", "teacher@learning.local", "teacherpassword", "TEACHER");
    var first = user("Тимур Иванов", "student1@learning.local", "student1password", "STUDENT");
    var second = user("Анастасия Орлова", "student2@learning.local", "student2password", "STUDENT");
    var profile = new Profile();
    profile.setUser(teacher);
    profile.setBio("Преподаватель курсов по базам данных и архитектуре ПО.");
    profiles.save(profile);
    var databases = new Category();
    databases.setName("Базы данных");
    categories.save(databases);
    var architecture = new Category();
    architecture.setName("Архитектура ПО");
    categories.save(architecture);
    var sql = new Tag();
    sql.setName("SQL");
    tags.save(sql);
    var architectureTag = new Tag();
    architectureTag.setName("Архитектура");
    tags.save(architectureTag);
    var c =
        course(
            "Изучение SQL",
            "Курс по поиску данных, связям таблиц и транзакциям.",
            teacher,
            databases,
            sql);
    var other =
        course(
            "Архитектура ПО",
            "Курс по структуре программных систем, архитектурным стилям и разделению ответственности.",
            teacher,
            architecture,
            architectureTag);
    var m = module(c, "Запросы и связи таблиц");
    var om = module(other, "Основы архитектуры ПО");
    var l1 = lesson(m, "Поиск данных", 1, "Разбор SELECT, WHERE и сортировки результатов.");
    var l2 = lesson(m, "Соединение таблиц", 2, "Изучение разных типов JOIN");
    var l3 =
        lesson(
            om, "Архитектурные стили", 1, "Изучение слоистой, модульной и событийной архитектуры.");
    var e1 = enroll(first, c, "COMPLETED");
    enroll(second, c, "ACTIVE");
    var a = new Assignment();
    a.setLesson(l1);
    a.setTitle("Запросы к каталогу библиотеки");
    a.setDescription("Вывод названий книг и авторов с сортировкой по фамилии автора.");
    a.setMaxScore(20);
    a.setDueDate(clock.instant().plus(java.time.Duration.ofDays(21)));
    assignments.save(a);
    var work = new Submission();
    work.setAssignment(a);
    work.setStudent(first);
    work.setContent(
        "SELECT b.title, a.name FROM books b JOIN authors a ON b.author_id = a.id ORDER BY a.name;");
    work.setScore(18);
    work.setFeedback("Запрос верный. Можно добавить сортировку по названию книги.");
    work.setSubmittedAt(clock.instant().minusSeconds(7200));
    submissions.save(work);
    var quiz = new Quiz();
    quiz.setModule(m);
    quiz.setTitle("Проверка запросов SQL");
    quiz.setPassPercent(60);
    question(
        quiz,
        "Какое условие используется для отбора строк?",
        "SINGLE_CHOICE",
        List.of("WHERE", "ORDER BY", "LIMIT"),
        Set.of(0),
        1);
    question(
        quiz,
        "Какие операции используются для соединения таблиц?",
        "MULTIPLE_CHOICE",
        List.of("INNER JOIN", "LEFT JOIN", "DISTINCT"),
        Set.of(0, 1),
        2);
    quizzes.save(quiz);
    var result = new QuizSubmission();
    result.setQuiz(quiz);
    result.setStudent(first);
    result.setScore(100);
    result.setPassed(true);
    result.setTakenAt(clock.instant().minusSeconds(3600));
    results.save(result);
    var material = new LessonMaterial();
    material.setLesson(l1);
    material.setTitle("Описание SELECT в PostgreSQL");
    material.setUrl("https://www.postgresql.org/docs/current/sql-select.html");
    materials.save(material);
    var schedule = new LessonSchedule();
    schedule.setLesson(l2);
    schedule.setStartsAt(clock.instant().plus(java.time.Duration.ofDays(3)));
    schedule.setEndsAt(schedule.getStartsAt().plusSeconds(5400));
    schedule.setMeetingUrl("https://meet.example.org/sql-joins");
    schedules.save(schedule);
    for (var l : List.of(l1, l2)) {
      var p = new LessonProgress();
      p.setLesson(l);
      p.setStudent(first);
      p.setCompletedAt(clock.instant().minusSeconds(900));
      progress.save(p);
    }
    var review = new CourseReview();
    review.setCourse(c);
    review.setStudent(first);
    review.setRating(5);
    review.setComment("Понятные задания, особенно помогли примеры с соединением таблиц.");
    review.setCreatedAt(clock.instant());
    reviews.save(review);
  }

  /** Создаём пользователя и сразу сохраняем хеш пароля. */
  private User user(String name, String email, String password, String role) {
    var u = new User();
    u.setName(name);
    u.setEmail(email);
    u.setPassword(passwords.encode(password));
    u.setRole(role);
    return users.save(u);
  }

  /** Сохраняем опубликованный курс с категорией, преподавателем и тегом. */
  private Course course(
      String title, String description, User teacher, Category category, Tag tag) {
    var c = new Course();
    c.setTitle(title);
    c.setDescription(description);
    c.setTeacher(teacher);
    c.setCategory(category);
    c.setPublished(true);
    c.getTags().add(tag);
    return courses.save(c);
  }

  /** Добавляем первый модуль в отдельный курс. */
  private CourseModule module(Course course, String title) {
    var m = new CourseModule();
    m.setCourse(course);
    m.setTitle(title);
    m.setOrderIndex(1);
    return modules.save(m);
  }

  /** Сохраняем урок на указанной позиции в модуле. */
  private Lesson lesson(CourseModule module, String title, int order, String content) {
    var l = new Lesson();
    l.setModule(module);
    l.setTitle(title);
    l.setOrderIndex(order);
    l.setContent(content);
    return lessons.save(l);
  }

  /** Добавляем запись студента на курс с состоянием для демонстрации. */
  private Enrollment enroll(User student, Course course, String status) {
    var e = new Enrollment();
    e.setStudent(student);
    e.setCourse(course);
    e.setStatus(status);
    e.setEnrolledAt(clock.instant().minus(java.time.Duration.ofDays(5)));
    return enrollments.save(e);
  }

  /** Добавляем вопрос и варианты ответов, сохраняя обе стороны связи. */
  private void question(
      Quiz quiz, String text, String type, List<String> options, Set<Integer> correct, int order) {
    var q = new Question();
    q.setQuiz(quiz);
    q.setText(text);
    q.setType(type);
    q.setOrderIndex(order);
    for (int i = 0; i < options.size(); i++) {
      var o = new AnswerOption();
      o.setQuestion(q);
      o.setText(options.get(i));
      o.setCorrect(correct.contains(i));
      q.getOptions().add(o);
    }
    quiz.getQuestions().add(q);
  }
}
