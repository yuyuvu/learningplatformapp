package com.github.yuyuvu.learningplatformapp;

import static org.assertj.core.api.Assertions.assertThat;

import com.github.yuyuvu.learningplatformapp.controllers.Api;
import com.github.yuyuvu.learningplatformapp.support.ApiException;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

/** Одновременные запросы проверяются с отдельными транзакциями и подключениями к базе. */
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class ConcurrencyIntegrationTest extends IntegrationSupport {
  @Autowired PlatformTransactionManager manager;

  /** Отправляем четыре одновременные записи одного студента и проверяем один успех. */
  @Test
  void concurrentEnrollmentHasExactlyOneWinner() throws Exception {
    var gate = new CountDownLatch(1);
    try (var pool = Executors.newFixedThreadPool(4)) {
      var tasks = new java.util.ArrayList<java.util.concurrent.Future<Boolean>>();
      for (int i = 0; i < 4; i++)
        tasks.add(
            pool.submit(
                () -> {
                  gate.await();
                  as(otherStudent);
                  try {
                    learning.enroll(course.getId());
                    return true;
                  } catch (ApiException e) {
                    assertThat(e.getStatus().value()).isEqualTo(409);
                    return false;
                  } finally {
                    SecurityContextHolder.clearContext();
                  }
                }));
      gate.countDown();
      int success = 0;
      for (var future : tasks) if (future.get(30, TimeUnit.SECONDS)) success++;
      assertThat(success).isEqualTo(1);
    }
  }

  /** Одновременно отправляем четыре решения и проверяем отсутствие дублей. */
  @Test
  void concurrentSubmissionHasExactlyOneWinner() throws Exception {
    var a = assignment();
    var gate = new CountDownLatch(1);
    try (var pool = Executors.newFixedThreadPool(4)) {
      var tasks = new java.util.ArrayList<java.util.concurrent.Future<Boolean>>();
      for (int i = 0; i < 4; i++)
        tasks.add(
            pool.submit(
                () -> {
                  gate.await();
                  as(student);
                  try {
                    assignments.submit(a.id(), new Api.WorkInput("Ответ"));
                    return true;
                  } catch (ApiException e) {
                    assertThat(e.getStatus().value()).isEqualTo(409);
                    return false;
                  } finally {
                    SecurityContextHolder.clearContext();
                  }
                }));
      gate.countDown();
      int success = 0;
      for (var future : tasks) if (future.get(30, TimeUnit.SECONDS)) success++;
      assertThat(success).isEqualTo(1);
    }
  }

  /** Удаляем записи, которые конкурентные проверки сохранили в отдельных транзакциях. */
  @org.junit.jupiter.api.AfterEach
  void cleanup() {
    new TransactionTemplate(manager)
        .executeWithoutResult(
            s -> {
              em.createQuery(
                      "delete from Submission s where s.assignment.lesson.module.course.id=:id")
                  .setParameter("id", course.getId())
                  .executeUpdate();
              em.createQuery("delete from Assignment a where a.lesson.module.course.id=:id")
                  .setParameter("id", course.getId())
                  .executeUpdate();
              em.createQuery("delete from Enrollment e where e.course.id=:id")
                  .setParameter("id", course.getId())
                  .executeUpdate();
              courses.delete(courses.findById(course.getId()).orElseThrow());
              em.flush();
              tags.deleteById(tag.getId());
              categories.deleteById(category.getId());
              for (var user : List.of(admin, teacher, otherTeacher, student, otherStudent))
                users.deleteById(user.getId());
            });
    SecurityContextHolder.clearContext();
  }
}
