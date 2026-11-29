package com.github.yuyuvu.learningplatformapp.services;

import com.github.yuyuvu.learningplatformapp.controllers.Api;

/** Сервис для получения статистики обучения по одному курсу. */
public interface StatisticsService {
  /** Получаем агрегированную статистику курса после проверки преподавателя. */
  Api.CourseStats course(long id);
}
