package com.github.yuyuvu.learningplatformapp.repositories;

import com.github.yuyuvu.learningplatformapp.entities.Course;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Репозиторий для сохранения и получения курсов. */
public interface CourseRepository
    extends JpaRepository<Course, Long>, JpaSpecificationExecutor<Course> {
  /** Блокируем строку курса на время изменения связанных учебных данных. */
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select c from Course c where c.id=:id")
  Optional<Course> lock(@Param("id") long id);

  /** Получаем страницу курсов вместе с преподавателем и категорией, применяя условия поиска. */
  @EntityGraph(attributePaths = {"teacher", "category"})
  Page<Course> findAll(Specification<Course> specification, Pageable pageable);

  /** Загружаем курс с преподавателем, категорией и тегами для карточки. */
  @EntityGraph(attributePaths = {"teacher", "category", "tags"})
  @Query("select c from Course c where c.id=:id")
  Optional<Course> details(@Param("id") long id);

  /** Проверяем, используется ли категория хотя бы одним курсом. */
  boolean existsByCategoryId(long id);
}
