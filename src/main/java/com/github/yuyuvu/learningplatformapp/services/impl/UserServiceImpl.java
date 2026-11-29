package com.github.yuyuvu.learningplatformapp.services.impl;

import com.github.yuyuvu.learningplatformapp.controllers.Api;
import com.github.yuyuvu.learningplatformapp.entities.Profile;
import com.github.yuyuvu.learningplatformapp.entities.User;
import com.github.yuyuvu.learningplatformapp.repositories.ProfileRepository;
import com.github.yuyuvu.learningplatformapp.repositories.UserRepository;
import com.github.yuyuvu.learningplatformapp.security.Access;
import com.github.yuyuvu.learningplatformapp.security.TokenService;
import com.github.yuyuvu.learningplatformapp.services.UserService;
import com.github.yuyuvu.learningplatformapp.support.ApiException;
import com.github.yuyuvu.learningplatformapp.support.ApiMapper;
import com.github.yuyuvu.learningplatformapp.support.PageDto;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Сервис для регистрации, входа и управления учётными записями. */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class UserServiceImpl implements UserService {

  private final UserRepository users;
  private final ProfileRepository profiles;
  private final Access access;
  private final ApiMapper mapper;
  private final org.springframework.security.crypto.password.PasswordEncoder passwords;
  private final TokenService tokens;

  /** Регистрируем студента и сразу выдаём ему токен доступа. */
  @Override
  @Transactional
  public Api.Token register(Api.Register r) {
    var u = save(new Api.UserInput(r.name(), r.email(), "STUDENT", r.password()));
    return tokens.issue(u);
  }

  /** Проверяем email, пароль и активность аккаунта перед выдачей токена. */
  @Override
  public Api.Token login(Api.Login r) {
    checkPassword(r.password());
    var user = users.findByEmail(normalize(r.email())).filter(User::isActive);
    boolean valid =
        passwords.matches(
            r.password(),
            user.map(User::getPassword)
                .orElse("$2a$12$W1BhJrPC5ODG6eUrBzzS0uL8zzfvGLSuMJY5UXv7MsljM6J0.NVya"));
    if (user.isEmpty() || !valid)
      throw new ApiException(
          org.springframework.http.HttpStatus.UNAUTHORIZED, "Неверный email или пароль");
    return tokens.issue(user.get());
  }

  /** Создаём пользователя с выбранной ролью, операция доступна администратору. */
  @Override
  @Transactional
  public Api.UserView create(Api.UserInput r) {
    access.admin();
    return mapper.user(save(r));
  }

  /** Сохраняем нового пользователя с хешем пароля и выбранной ролью. */
  private User save(Api.UserInput r) {
    if (r.password() == null) throw ApiException.invalid("Укажите пароль");
    checkPassword(r.password());
    var u = new User();
    u.setName(r.name().strip());
    u.setEmail(normalize(r.email()));
    u.setPassword(passwords.encode(r.password()));
    u.setRole(r.role());
    users.saveAndFlush(u);
    log.atInfo().addKeyValue("userId", u.getId()).log("Создан пользователь");
    return u;
  }

  /** Изменяем учётную запись, сохраняя связанные курсы и последнего администратора. */
  @Override
  @Transactional
  public Api.UserView update(long id, Api.UserInput r) {
    access.admin();
    users.lockAdmins();
    var u = users.lock(id).orElseThrow(ApiException::missing);
    if (!u.isActive()) throw ApiException.conflict("Пользователь отключён");
    if (u.getRole().equals("ADMIN")
        && !r.role().equals("ADMIN")
        && users.countByRoleAndActiveTrue("ADMIN") <= 1)
      throw ApiException.conflict("Нельзя изменить роль последнего администратора");
    if (!r.role().equals(u.getRole())
        && (!u.getCoursesTaught().isEmpty() || !u.getEnrollments().isEmpty()))
      throw ApiException.conflict(
          "Нельзя изменить роль пользователя с курсами или записями на обучение");
    u.setName(r.name().strip());
    u.setEmail(normalize(r.email()));
    u.setRole(r.role());
    if (r.password() != null) {
      checkPassword(r.password());
      u.setPassword(passwords.encode(r.password()));
    }
    users.flush();
    return mapper.user(u);
  }

  /** Отключаем пользователя с сохранением работ и результатов обучения. */
  @Override
  @Transactional
  public void delete(long id) {
    access.admin();
    users.lockAdmins();
    var u = users.lock(id).orElseThrow(ApiException::missing);
    if (!u.isActive()) return;
    if (u.getRole().equals("ADMIN") && users.countByRoleAndActiveTrue("ADMIN") <= 1)
      throw ApiException.conflict("Нельзя удалить последнего администратора");
    if (!u.getCoursesTaught().isEmpty())
      throw ApiException.conflict("Сначала передайте курсы другому преподавателю");
    u.setActive(false);
    log.atInfo().addKeyValue("userId", id).log("Пользователь отключён");
  }

  /** Получаем учётную запись пользователя, выполнившего запрос. */
  @Override
  public Api.UserView me() {
    return mapper.user(access.current());
  }

  /** Получаем пользователя по идентификатору для администратора. */
  @Override
  public Api.UserView get(long id) {
    access.admin();
    return mapper.user(users.findById(id).orElseThrow(ApiException::missing));
  }

  /** Получаем страницу пользователей без передачи паролей. */
  @Override
  public PageDto<Api.UserView> list(Pageable p) {
    access.admin();
    return PageDto.from(users.findAll(p).map(mapper::user));
  }

  /** Получаем дополнительные сведения из собственного профиля. */
  @Override
  public Api.ProfileView profile() {
    return mapper.profile(
        profiles.findByUserId(access.current().getId()).orElseThrow(ApiException::missing));
  }

  /** Создаём или изменяем свой профиль, сохраняя связь с пользователем. */
  @Override
  @Transactional
  public Api.ProfileView saveProfile(Api.ProfileInput r) {
    var user = users.lock(access.current().getId()).orElseThrow(ApiException::missing);
    var p =
        profiles
            .findByUserId(user.getId())
            .orElseGet(
                () -> {
                  var n = new Profile();
                  n.setUser(user);
                  return n;
                });
    p.setBio(r.bio());
    p.setAvatarUrl(r.avatarUrl());
    return mapper.profile(profiles.saveAndFlush(p));
  }

  /** Удаляем только профиль, учётная запись пользователя сохраняется. */
  @Override
  @Transactional
  public void deleteProfile() {
    var user = users.lock(access.current().getId()).orElseThrow(ApiException::missing);
    profiles
        .findByUserId(user.getId())
        .ifPresent(
            p -> {
              user.setProfile(null);
              profiles.delete(p);
            });
  }

  /** Проверяем длину пароля. */
  private void checkPassword(String password) {
    if (password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72)
      throw ApiException.invalid("Пароль должен занимать не более 72 байт UTF-8");
  }

  /** Убираем внешние пробелы и приводим email к нижнему регистру. */
  private String normalize(String value) {
    return value.strip().toLowerCase(Locale.ROOT);
  }
}
