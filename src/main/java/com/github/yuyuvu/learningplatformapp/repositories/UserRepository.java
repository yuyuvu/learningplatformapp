package com.github.yuyuvu.learningplatformapp.repositories;

import com.github.yuyuvu.learningplatformapp.entities.User;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Репозиторий для сохранения и получения пользователей. */
public interface UserRepository extends JpaRepository<User, Long> {
  /** Находим пользователя по email. */
  Optional<User> findByEmail(String email);

  /** Считаем действующие аккаунты с указанной ролью. */
  long countByRoleAndActiveTrue(String role);

  /** Блокируем учётную запись перед изменением роли или активности. */
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select u from User u where u.id=:id")
  Optional<User> lock(@Param("id") long id);

  /**
   * Блокируем записи администраторов в одном порядке перед проверкой последнего активного аккаунта.
   */
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select u from User u where u.role='ADMIN' order by u.id")
  List<User> lockAdmins();
}
