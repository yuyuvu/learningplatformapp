package com.github.yuyuvu.learningplatformapp.support;

import com.github.yuyuvu.learningplatformapp.controllers.Api;
import com.github.yuyuvu.learningplatformapp.entities.Assignment;
import com.github.yuyuvu.learningplatformapp.entities.Category;
import com.github.yuyuvu.learningplatformapp.entities.Course;
import com.github.yuyuvu.learningplatformapp.entities.CourseModule;
import com.github.yuyuvu.learningplatformapp.entities.CourseReview;
import com.github.yuyuvu.learningplatformapp.entities.Enrollment;
import com.github.yuyuvu.learningplatformapp.entities.Lesson;
import com.github.yuyuvu.learningplatformapp.entities.LessonMaterial;
import com.github.yuyuvu.learningplatformapp.entities.LessonSchedule;
import com.github.yuyuvu.learningplatformapp.entities.Profile;
import com.github.yuyuvu.learningplatformapp.entities.QuizSubmission;
import com.github.yuyuvu.learningplatformapp.entities.Submission;
import com.github.yuyuvu.learningplatformapp.entities.Tag;
import com.github.yuyuvu.learningplatformapp.entities.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/** Преобразование сущностей в ответы API внутри открытой транзакции. */
@Mapper(componentModel = "spring", unmappedTargetPolicy = org.mapstruct.ReportingPolicy.ERROR)
public interface ApiMapper {
  /** Преобразование данных пользователя в ответ API. */
  Api.UserView user(User value);

  /** Преобразование данных профиля в ответ API. */
  Api.ProfileView profile(Profile value);

  /** Преобразование данных категории в ответ API. */
  Api.NamedView category(Category value);

  /** Преобразование данных тега в ответ API. */
  Api.NamedView tag(Tag value);

  /** Преобразование данных курса в ответ API. */
  @Mapping(target = "teacherId", source = "teacher.id")
  @Mapping(target = "teacherName", source = "teacher.name")
  @Mapping(target = "categoryId", source = "category.id")
  @Mapping(target = "categoryName", source = "category.name")
  Api.CourseView course(Course value);

  /** Преобразование данных модуля в ответ API. */
  @Mapping(target = "courseId", source = "course.id")
  Api.ModuleView module(CourseModule value);

  /** Преобразование данных урока в ответ API. */
  @Mapping(target = "moduleId", source = "module.id")
  Api.LessonView lesson(Lesson value);

  /** Преобразование данных записи на курс в ответ API. */
  @Mapping(target = "courseId", source = "course.id")
  @Mapping(target = "studentId", source = "student.id")
  Api.EnrollmentView enrollment(Enrollment value);

  /** Преобразование данных материала в ответ API. */
  @Mapping(target = "lessonId", source = "lesson.id")
  Api.MaterialView material(LessonMaterial value);

  /** Преобразование данных занятия в ответ API. */
  @Mapping(target = "lessonId", source = "lesson.id")
  Api.ScheduleView schedule(LessonSchedule value);

  /** Преобразование данных задания в ответ API. */
  @Mapping(target = "lessonId", source = "lesson.id")
  Api.AssignmentView assignment(Assignment value);

  /** Преобразование данных решения в ответ API. */
  @Mapping(target = "assignmentId", source = "assignment.id")
  @Mapping(target = "studentId", source = "student.id")
  Api.SubmissionView submission(Submission value);

  /** Преобразование данных результата теста в ответ API. */
  @Mapping(target = "quizId", source = "quiz.id")
  @Mapping(target = "studentId", source = "student.id")
  Api.QuizResult result(QuizSubmission value);

  /** Преобразование данных отзыва в ответ API. */
  @Mapping(target = "studentId", source = "student.id")
  Api.ReviewView review(CourseReview value);
}
