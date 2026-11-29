package com.github.yuyuvu.learningplatformapp;

import static org.assertj.core.api.Assertions.assertThat;

import com.github.yuyuvu.learningplatformapp.config.DemoData;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

/** Проверяем, что обычный запуск даёт согласованные данные для демонстрации всех видов связей. */
@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = "app.demo.enabled=true")
@Transactional
class DemoDataIntegrationTest {
  @Autowired JdbcTemplate jdbc;
  @Autowired DemoData demo;

  /** Проверяем все виды демонстрационных записей и повторное заполнение без дублей. */
  @Test
  void demoCoversAllEntitiesAndDoesNotDuplicateOnRestart() {
    demo.run(null);
    demo.run(null);
    assertThat(jdbc.queryForObject("select count(*) from users", Integer.class)).isEqualTo(4);
    assertThat(jdbc.queryForObject("select count(*) from courses", Integer.class)).isEqualTo(2);
    for (var table :
        java.util.List.of(
            "profiles",
            "categories",
            "tags",
            "course_modules",
            "lessons",
            "enrollments",
            "assignments",
            "submissions",
            "quizzes",
            "questions",
            "answer_options",
            "quiz_submissions",
            "course_reviews",
            "lesson_materials",
            "lesson_schedules",
            "lesson_progress",
            "course_tags"))
      assertThat(jdbc.queryForObject("select count(*) from " + table, Integer.class))
          .as(table)
          .isPositive();
  }
}
