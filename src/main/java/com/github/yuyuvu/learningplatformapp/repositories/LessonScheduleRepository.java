package com.github.yuyuvu.learningplatformapp.repositories;

import com.github.yuyuvu.learningplatformapp.entities.LessonSchedule;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Репозиторий для сохранения и получения расписания занятий. */
public interface LessonScheduleRepository extends JpaRepository<LessonSchedule, Long> {
  /** Получаем занятия урока в порядке времени начала. */
  List<LessonSchedule> findByLessonIdOrderByStartsAt(long id);

  /** Выбираем занятия курса, пересекающие указанный промежуток времени. */
  @Query(
      "select s from LessonSchedule s join fetch s.lesson l join fetch l.module m where m.course.id=:id and s.startsAt < :end and s.endsAt > :start order by s.startsAt")
  List<LessonSchedule> calendar(
      @Param("id") long id,
      @Param("start") java.time.Instant start,
      @Param("end") java.time.Instant end);
}
