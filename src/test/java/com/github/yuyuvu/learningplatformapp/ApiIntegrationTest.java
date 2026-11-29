package com.github.yuyuvu.learningplatformapp;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.github.yuyuvu.learningplatformapp.controllers.Api;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.context.SecurityContextHolder;

/** Проверки HTTP-ответов, валидации, ролей и защиты чужих данных. */
class ApiIntegrationTest extends IntegrationSupport {
  /** Проверяем код 401, ошибку и наличие идентификатора запроса без токена. */
  @Test
  void anonymousRequestGetsUnauthorizedError() throws Exception {
    SecurityContextHolder.clearContext();
    mvc.perform(get("/api/courses"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.detail").value("Для доступа необходим действующий токен"))
        .andExpect(header().exists("X-Request-Id"));
  }

  /** Выполняем вход и используем настоящий токен для получения своей учётной записи. */
  @Test
  void realLoginReturnsUsableToken() throws Exception {
    SecurityContextHolder.clearContext();
    var response =
        mvc.perform(
                post("/api/auth/login")
                    .contentType("application/json")
                    .content(body(new Api.Login(student.getEmail(), "learningpassword"))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.expiresIn").value(3600))
            .andReturn();
    String token =
        json.readTree(response.getResponse().getContentAsString()).get("accessToken").asString();
    mvc.perform(get("/api/users/me").header("Authorization", "Bearer " + token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(student.getId()));
  }

  /** Регистрируем студента и проверяем отказ при повторном email. */
  @Test
  void registrationCreatesStudentAndRejectsDuplicateEmail() throws Exception {
    var input = new Api.Register("Новый студент", "new-student@example.org", "studentpassword");
    mvc.perform(post("/api/auth/register").contentType("application/json").content(body(input)))
        .andExpect(status().isCreated());
    mvc.perform(post("/api/auth/register").contentType("application/json").content(body(input)))
        .andExpect(status().isConflict());
  }

  /** Проверяем отказ во входе с неверным паролем. */
  @Test
  void invalidCredentialsGetUnauthorized() throws Exception {
    mvc.perform(
            post("/api/auth/login")
                .contentType("application/json")
                .content(body(new Api.Login(student.getEmail(), "wrong-password"))))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.detail").value("Неверный email или пароль"));
  }

  /** Проверяем, что студенту недоступно создание курса. */
  @Test
  void studentCannotCreateCourse() throws Exception {
    mvc.perform(
            post("/api/courses")
                .with(auth(student))
                .contentType("application/json")
                .content(
                    body(
                        new Api.CourseInput(
                            "Курс",
                            "Описание",
                            category.getId(),
                            teacher.getId(),
                            Set.of(),
                            true))))
        .andExpect(status().isForbidden());
  }

  /** Проверяем отказ при изменении курса другим преподавателем. */
  @Test
  void anotherTeacherCannotChangeCourse() throws Exception {
    mvc.perform(
            put("/api/courses/" + course.getId())
                .with(auth(otherTeacher))
                .contentType("application/json")
                .content(
                    body(
                        new Api.CourseInput(
                            "Изменение",
                            "Описание",
                            category.getId(),
                            teacher.getId(),
                            Set.of(),
                            true))))
        .andExpect(status().isForbidden());
  }

  /** Проверяем доступ к уроку и тесту без записи на курс. */
  @Test
  void unregisteredStudentCannotReadLessonOrTakeQuiz() throws Exception {
    var q = quiz();
    mvc.perform(get("/api/lessons/" + lesson.getId()).with(auth(otherStudent)))
        .andExpect(status().isForbidden());
    mvc.perform(
            post("/api/quizzes/" + q.id() + "/submissions")
                .with(auth(otherStudent))
                .contentType("application/json")
                .content(body(new Api.QuizAnswers(Map.of()))))
        .andExpect(status().isForbidden());
  }

  /** Проверяем, что студент не получает чужую работу по известному id. */
  @Test
  void anotherStudentCannotReadForeignWork() throws Exception {
    var a = assignment();
    as(student);
    var s = assignments.submit(a.id(), new Api.WorkInput("Ответ"));
    mvc.perform(get("/api/submissions/" + s.id()).with(auth(otherStudent)))
        .andExpect(status().isNotFound());
  }

  /** Проверяем защиту результата теста от другого студента. */
  @Test
  void anotherStudentCannotReadForeignQuizResult() throws Exception {
    var q = quiz();
    as(student);
    var r = quizzes.take(q.id(), new Api.QuizAnswers(correct(q)));
    mvc.perform(get("/api/quiz-submissions/" + r.id()).with(auth(otherStudent)))
        .andExpect(status().isNotFound());
  }

  /** Проверяем наличие сообщения о незаполненном поле в ответе API. */
  @Test
  void validationMessagesArePresent() throws Exception {
    mvc.perform(
            post("/api/categories")
                .with(auth(admin))
                .contentType("application/json")
                .content("{\"name\":\"\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0]").value("name: Укажите название"));
  }

  /** Передаём недопустимый размер страницы и поле сортировки. */
  @Test
  void invalidPaginationAndSortingAreRejected() throws Exception {
    mvc.perform(get("/api/courses?size=101").with(auth(student)))
        .andExpect(status().isBadRequest());
    mvc.perform(get("/api/courses?sort=password").with(auth(student)))
        .andExpect(status().isBadRequest());
  }

  /** Проверяем отказ при времени окончания раньше начала занятия. */
  @Test
  void invalidScheduleIsRejected() throws Exception {
    mvc.perform(
            post("/api/lessons/" + lesson.getId() + "/schedules")
                .with(auth(teacher))
                .contentType("application/json")
                .content(
                    body(
                        new Api.ScheduleInput(
                            Instant.now().plusSeconds(100),
                            Instant.now(),
                            "https://meet.example.org/lesson"))))
        .andExpect(status().isBadRequest());
  }

  /** Проверяем неверный JSON и попытку передать роль при публичной регистрации. */
  @Test
  void malformedRequestAndUnknownFieldAreRejected() throws Exception {
    mvc.perform(
            post("/api/categories").with(auth(admin)).contentType("application/json").content("{"))
        .andExpect(status().isBadRequest());
    mvc.perform(
            post("/api/auth/register")
                .contentType("application/json")
                .content(
                    "{\"name\":\"Имя\",\"email\":\"user@example.org\",\"password\":\"somepassword\",\"role\":\"ADMIN\"}"))
        .andExpect(status().isBadRequest());
  }

  /** Проверяем совместную работу поиска, фильтров и размера страницы. */
  @Test
  void catalogFiltersAndPaginationWork() throws Exception {
    mvc.perform(
            get("/api/courses")
                .param("query", "запросам")
                .param("categoryId", category.getId().toString())
                .param("tagId", tag.getId().toString())
                .param("size", "1")
                .with(auth(student)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.totalElements").value(1))
        .andExpect(jsonPath("$.content[0].id").value(course.getId()));
  }

  /** Проверяем, что неопубликованный курс доступен его преподавателю и закрыт студенту. */
  @Test
  void draftCourseIsHiddenFromStudents() throws Exception {
    course.setPublished(false);
    courses.saveAndFlush(course);
    mvc.perform(get("/api/courses/" + course.getId()).with(auth(student)))
        .andExpect(status().isForbidden());
    mvc.perform(get("/api/courses/" + course.getId()).with(auth(teacher)))
        .andExpect(status().isOk());
  }

  /** Проверяем, что API не раскрывает студенту правильные ответы. */
  @Test
  void studentCannotSeeCorrectQuizAnswers() throws Exception {
    var q = quiz();
    mvc.perform(get("/api/quizzes/" + q.id()).with(auth(student)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.questions[0].options[0].correct").isEmpty());
  }

  /** Отключаем пользователя и проверяем отказ с его прежней ролью. */
  @Test
  void deletedAccountCannotUseOldToken() throws Exception {
    as(admin);
    userService.delete(otherStudent.getId());
    mvc.perform(get("/api/users/me").with(auth(otherStudent))).andExpect(status().isForbidden());
  }

  /** Проверяем запрет отключения последнего активного администратора. */
  @Test
  void lastAdminCannotBeDeleted() throws Exception {
    as(admin);
    for (var u : users.findAll())
      if (u.getRole().equals("ADMIN") && !u.getId().equals(admin.getId())) {
        u.setActive(false);
        users.save(u);
      }
    mvc.perform(delete("/api/users/" + admin.getId()).with(auth(admin)))
        .andExpect(status().isConflict());
  }

  /** Проверяем публичное описание API, учебные маршруты и настройку JWT в Swagger. */
  @Test
  void swaggerIsPublicAndContainsAllControllers() throws Exception {
    SecurityContextHolder.clearContext();
    mvc.perform(get("/v3/api-docs"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.paths['/api/courses']").exists())
        .andExpect(jsonPath("$.paths['/api/quizzes/{id}/submissions']").exists())
        .andExpect(jsonPath("$.components.securitySchemes.bearerAuth").exists());
  }

  /** Проверяем код 404 для отсутствующего маршрута. */
  @Test
  void unknownPathReturns404() throws Exception {
    mvc.perform(get("/api/does-not-exist").with(auth(student))).andExpect(status().isNotFound());
  }

  /** Проверяем, что пустой элемент вложенного списка даёт ошибку запроса. */
  @Test
  void nullQuestionIsRejected() throws Exception {
    mvc.perform(
            post("/api/modules/" + module.getId() + "/quiz")
                .with(auth(teacher))
                .contentType("application/json")
                .content("{\"title\":\"Тест\",\"passPercent\":60,\"questions\":[null]}"))
        .andExpect(status().isBadRequest());
  }

  /** Оценка ноль допустима, но отсутствие поля оценки не должно подменяться нулём. */
  @Test
  void missingGradeIsRejected() throws Exception {
    var a = assignment();
    as(student);
    var s = assignments.submit(a.id(), new Api.WorkInput("Ответ"));
    mvc.perform(
            patch("/api/submissions/" + s.id() + "/grade")
                .with(auth(teacher))
                .contentType("application/json")
                .content("{\"feedback\":\"Комментарий\"}"))
        .andExpect(status().isBadRequest());
  }

  /** Проверяем ограничение BCrypt для многобайтового пароля при входе. */
  @Test
  void longUtf8PasswordGetsValidationError() throws Exception {
    mvc.perform(
            post("/api/auth/login")
                .contentType("application/json")
                .content(body(new Api.Login(student.getEmail(), "я".repeat(40)))))
        .andExpect(status().isBadRequest());
  }
}
