package com.github.yuyuvu.learningplatformapp;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Класс для запуска учебной платформы с настройками Spring Boot. */
@SpringBootApplication
public class LearningPlatformApplication {
  /** Запускаем приложение и создаём необходимые компоненты Spring. */
  public static void main(String[] args) {
    SpringApplication.run(LearningPlatformApplication.class, args);
  }
}
