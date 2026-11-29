package com.github.yuyuvu.learningplatformapp.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.util.LinkedHashSet;
import java.util.Set;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Тег используется для поиска курсов по отдельным темам. */
@Entity
@Table(name = "tags")
@Getter
@Setter
@NoArgsConstructor
public class Tag {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Version private long version;

  @Column(nullable = false, unique = true, length = 60)
  private String name;

  @ManyToMany(mappedBy = "tags", fetch = FetchType.LAZY)
  private Set<Course> courses = new LinkedHashSet<>();

  @Column(nullable = false, unique = true, length = 60)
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
