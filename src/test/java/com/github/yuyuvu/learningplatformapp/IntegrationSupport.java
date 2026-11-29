package com.github.yuyuvu.learningplatformapp;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

import com.github.yuyuvu.learningplatformapp.controllers.Api;
import com.github.yuyuvu.learningplatformapp.entities.Category;
import com.github.yuyuvu.learningplatformapp.entities.Course;
import com.github.yuyuvu.learningplatformapp.entities.CourseModule;
import com.github.yuyuvu.learningplatformapp.entities.Enrollment;
import com.github.yuyuvu.learningplatformapp.entities.Lesson;
import com.github.yuyuvu.learningplatformapp.entities.Tag;
import com.github.yuyuvu.learningplatformapp.entities.User;
import com.github.yuyuvu.learningplatformapp.repositories.CategoryRepository;
import com.github.yuyuvu.learningplatformapp.repositories.CourseModuleRepository;
import com.github.yuyuvu.learningplatformapp.repositories.CourseRepository;
import com.github.yuyuvu.learningplatformapp.repositories.EnrollmentRepository;
import com.github.yuyuvu.learningplatformapp.repositories.LessonRepository;
import com.github.yuyuvu.learningplatformapp.repositories.TagRepository;
import com.github.yuyuvu.learningplatformapp.repositories.UserRepository;
import com.github.yuyuvu.learningplatformapp.services.AssignmentService;
import com.github.yuyuvu.learningplatformapp.services.CatalogService;
import com.github.yuyuvu.learningplatformapp.services.ContentService;
import com.github.yuyuvu.learningplatformapp.services.LearningService;
import com.github.yuyuvu.learningplatformapp.services.QuizService;
import com.github.yuyuvu.learningplatformapp.services.StatisticsService;
import com.github.yuyuvu.learningplatformapp.services.UserService;
import jakarta.persistence.EntityManager;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

/** Подготовка отдельных данных для проверок репозиториев, сервисов и API. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
abstract class IntegrationSupport {
  /** Очищаем пользователя после каждой проверки. */
  @org.junit.jupiter.api.AfterEach
  void clearSecurity() {
    SecurityContextHolder.clearContext();
  }

  @Autowired UserRepository users;
  @Autowired CategoryRepository categories;
  @Autowired TagRepository tags;
  @Autowired CourseRepository courses;
  @Autowired CourseModuleRepository modules;
  @Autowired LessonRepository lessons;
  @Autowired EnrollmentRepository enrollments;
  @Autowired UserService userService;
  @Autowired CatalogService catalog;
  @Autowired ContentService content;
  @Autowired LearningService learning;
  @Autowired AssignmentService assignments;
  @Autowired QuizService quizzes;
  @Autowired StatisticsService statistics;
  @Autowired EntityManager em;
  @Autowired MockMvc mvc;
  @Autowired ObjectMapper json;
  User admin, teacher, otherTeacher, student, otherStudent;
  Course course;
  CourseModule module;
  Lesson lesson;
  Category category;
  Tag tag;
  private static final String HASH =
      new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder(4)
          .encode("learningpassword");

  /** Создаём отдельные записи перед тестом. После проверки изменения откатываются транзакцией. */
  @BeforeEach
  void prepare() {
    var suffix = UUID.randomUUID().toString();
    admin = user("admin-" + suffix, "ADMIN");
    teacher = user("teacher-" + suffix, "TEACHER");
    otherTeacher = user("another-" + suffix, "TEACHER");
    student = user("student-" + suffix, "STUDENT");
    otherStudent = user("second-" + suffix, "STUDENT");
    category = new Category();
    category.setName("Категория " + suffix);
    categories.save(category);
    tag = new Tag();
    tag.setName("Тег " + suffix);
    tags.save(tag);
    course = new Course();
    course.setTitle("Курс по запросам");
    course.setDescription("Практика запросов и работы с таблицами");
    course.setCategory(category);
    course.setTeacher(teacher);
    course.setPublished(true);
    course.getTags().add(tag);
    courses.save(course);
    module = new CourseModule();
    module.setCourse(course);
    module.setTitle("Первый модуль");
    module.setOrderIndex(1);
    modules.save(module);
    lesson = new Lesson();
    lesson.setModule(module);
    lesson.setTitle("Урок с заданием");
    lesson.setContent("Материалы урока");
    lesson.setOrderIndex(1);
    lessons.save(lesson);
    var enrollment = new Enrollment();
    enrollment.setCourse(course);
    enrollment.setStudent(student);
    enrollment.setEnrolledAt(Instant.now());
    enrollment.setStatus("ACTIVE");
    enrollments.saveAndFlush(enrollment);
    as(teacher);
  }

  /** Сохраняем пользователя с известным тестовым паролем. */
  User user(String name, String role) {
    var u = new User();
    u.setName(name);
    u.setEmail(name + "@example.org");
    u.setPassword(HASH);
    u.setRole(role);
    return users.save(u);
  }

  /** Устанавливаем пользователя для прямого вызова бизнес-сервиса в тесте. */
  void as(User user) {
    SecurityContextHolder.getContext()
        .setAuthentication(
            new UsernamePasswordAuthenticationToken(
                user.getId().toString(),
                null,
                List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole()))));
  }

  /** Добавляем проверенный тестовый JWT к HTTP-запросу. */
  RequestPostProcessor auth(User user) {
    return jwt()
        .jwt(j -> j.subject(user.getId().toString()))
        .authorities(new SimpleGrantedAuthority("ROLE_" + user.getRole()));
  }

  /** Подготавливаем небольшое задание со сроком сдачи в будущем. */
  Api.AssignmentView assignment() {
    as(teacher);
    return assignments.saveAssignment(
        lesson.getId(),
        null,
        new Api.AssignmentInput(
            "Задание", "Составьте запрос", Instant.now().plus(Duration.ofDays(2)), 20));
  }

  /** Подготавливаем тест с одиночным и множественным выбором. */
  Api.QuizView quiz() {
    as(teacher);
    return quizzes.saveQuiz(
        module.getId(),
        null,
        new Api.QuizInput(
            "Проверка знаний",
            60,
            List.of(
                new Api.QuestionInput(
                    "Отбор строк",
                    "SINGLE_CHOICE",
                    List.of(
                        new Api.OptionInput("WHERE", true),
                        new Api.OptionInput("ORDER BY", false))),
                new Api.QuestionInput(
                    "Соединение таблиц",
                    "MULTIPLE_CHOICE",
                    List.of(
                        new Api.OptionInput("INNER JOIN", true),
                        new Api.OptionInput("LEFT JOIN", true),
                        new Api.OptionInput("DISTINCT", false))))));
  }

  /** Выбираем все правильные ответы из преподавательского представления теста. */
  Map<Long, Set<Long>> correct(Api.QuizView quiz) {
    return quiz.questions().stream()
        .collect(
            java.util.stream.Collectors.toMap(
                Api.QuestionView::id,
                q ->
                    q.options().stream()
                        .filter(o -> Boolean.TRUE.equals(o.correct()))
                        .map(Api.OptionView::id)
                        .collect(java.util.stream.Collectors.toSet())));
  }

  /** Возвращаем JSON для запроса к контроллеру. */
  String body(Object value) {
    return json.writeValueAsString(value);
  }
}
