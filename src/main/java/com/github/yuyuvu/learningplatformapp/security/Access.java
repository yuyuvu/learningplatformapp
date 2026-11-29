package com.github.yuyuvu.learningplatformapp.security;

import com.github.yuyuvu.learningplatformapp.entities.Course;
import com.github.yuyuvu.learningplatformapp.entities.Enrollment;
import com.github.yuyuvu.learningplatformapp.entities.User;
import com.github.yuyuvu.learningplatformapp.repositories.EnrollmentRepository;
import com.github.yuyuvu.learningplatformapp.repositories.UserRepository;
import com.github.yuyuvu.learningplatformapp.support.ApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/** Проверяем пользователя и его отношение к курсу до выполнения бизнес-операций. */
@Component
@RequiredArgsConstructor
public class Access {
  private final UserRepository users;
  private final EnrollmentRepository enrollments;

  /** Находим действующего пользователя по идентификатору из проверенного токена. */
  public User current() {
    var auth = SecurityContextHolder.getContext().getAuthentication();
    if (auth == null) throw new AccessDeniedException("Требуется вход");
    try {
      var user =
          users
              .findById(Long.parseLong(auth.getName()))
              .filter(User::isActive)
              .orElseThrow(() -> new AccessDeniedException("Учётная запись недоступна"));
      if (auth.getAuthorities().stream()
          .noneMatch(x -> x.getAuthority().equals("ROLE_" + user.getRole())))
        throw new AccessDeniedException("Роль пользователя была изменена");
      return user;
    } catch (NumberFormatException e) {
      throw new AccessDeniedException("Некорректный пользователь");
    }
  }

  /** Проверяем, что запрос выполняет администратор. */
  public void admin() {
    if (!current().getRole().equals("ADMIN"))
      throw new AccessDeniedException("Требуются права администратора");
  }

  /** Разрешаем редактирование администратору и преподавателю именно этого курса. */
  public void manage(Course course) {
    var user = current();
    if (!user.getRole().equals("ADMIN")
        && !(user.getRole().equals("TEACHER") && course.getTeacher().getId().equals(user.getId())))
      throw new AccessDeniedException("Нет доступа к управлению курсом");
  }

  /** Проверяем возможность просмотра курса, который ещё не опубликован. */
  public void browse(Course course) {
    if (!course.isPublished()) manage(course);
    else current();
  }

  /** Открываем учебные материалы преподавателю курса, администратору и записанному студенту. */
  public void study(Course course) {
    var user = current();
    if (user.getRole().equals("STUDENT")) {
      enrollment(course);
    } else manage(course);
  }

  /** Находим запись текущего студента на курс и запрещаем работу с чужими данными. */
  public Enrollment enrollment(Course course) {
    var user = current();
    if (!user.getRole().equals("STUDENT"))
      throw new AccessDeniedException("Операция доступна студенту");
    return enrollments
        .findByCourseIdAndStudentId(course.getId(), user.getId())
        .orElseThrow(() -> new AccessDeniedException("Сначала запишитесь на курс"));
  }

  /**
   * Для новых работ требуется активная запись на курс, завершённый курс доступен только для чтения.
   */
  public Enrollment active(Course course) {
    var e = enrollment(course);
    if (!e.getStatus().equals("ACTIVE"))
      throw ApiException.conflict("Обучение на курсе уже завершено");
    return e;
  }
}
