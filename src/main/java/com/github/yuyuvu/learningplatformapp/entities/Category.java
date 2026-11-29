package com.github.yuyuvu.learningplatformapp.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Категория объединяет курсы по направлению обучения. */
@Entity
@Table(name = "categories")
@Getter
@Setter
@NoArgsConstructor
public class Category {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Version private long version;

  @Column(nullable = false, unique = true, length = 100)
  private String name;

  @Column(nullable = false, unique = true, length = 100)
  private String nameKey;

  /**
   * Сохраняем название без внешних пробелов и отдельный ключ для проверки дублей без учёта
   * регистра.
   */
  @jakarta.persistence.PrePersist
  @jakarta.persistence.PreUpdate
  void normalizeName() {
    name = name.strip();
    nameKey = name.toLowerCase(java.util.Locale.ROOT);
  }
}
