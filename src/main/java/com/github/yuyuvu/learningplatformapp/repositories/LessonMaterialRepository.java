package com.github.yuyuvu.learningplatformapp.repositories;

import com.github.yuyuvu.learningplatformapp.entities.LessonMaterial;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** Репозиторий для сохранения и получения материалов урока. */
public interface LessonMaterialRepository extends JpaRepository<LessonMaterial, Long> {
  /** Получаем связанные с уроком записи в порядке идентификаторов. */
  List<LessonMaterial> findByLessonIdOrderById(long id);
}
