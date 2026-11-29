package com.github.yuyuvu.learningplatformapp.repositories;

import com.github.yuyuvu.learningplatformapp.entities.Profile;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Репозиторий для сохранения и получения профилей. */
public interface ProfileRepository extends JpaRepository<Profile, Long> {
  /** Находим профиль по идентификатору его владельца. */
  Optional<Profile> findByUserId(long userId);
}
