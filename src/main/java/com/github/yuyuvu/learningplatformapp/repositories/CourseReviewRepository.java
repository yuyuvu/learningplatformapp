package com.github.yuyuvu.learningplatformapp.repositories;

import com.github.yuyuvu.learningplatformapp.entities.CourseReview;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/** Репозиторий для сохранения и получения отзывов. */
public interface CourseReviewRepository extends JpaRepository<CourseReview, Long> {
  /** Находим единственный отзыв студента о курсе. */
  Optional<CourseReview> findByCourseIdAndStudentId(long courseId, long studentId);

  /** Получаем страницу отзывов по курсу, загружая связи для ответа API. */
  @EntityGraph(attributePaths = {"student"})
  Page<CourseReview> findByCourseId(long courseId, Pageable page);
}
