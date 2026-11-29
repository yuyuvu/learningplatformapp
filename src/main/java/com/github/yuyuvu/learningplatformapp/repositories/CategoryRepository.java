package com.github.yuyuvu.learningplatformapp.repositories;

import com.github.yuyuvu.learningplatformapp.entities.Category;
import org.springframework.data.jpa.repository.JpaRepository;

/** Репозиторий для сохранения и получения категорий. */
public interface CategoryRepository extends JpaRepository<Category, Long> {
  /** Проверяем, существует ли такое название без учёта регистра. */
  boolean existsByNameIgnoreCase(String name);

  /** Проверяем повтор названия, исключая изменяемую запись. */
  boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);
}
