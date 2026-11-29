package com.github.yuyuvu.learningplatformapp.services;

import com.github.yuyuvu.learningplatformapp.controllers.Api;
import com.github.yuyuvu.learningplatformapp.support.PageDto;
import org.springframework.data.domain.Pageable;

/** Сервис для регистрации, входа и управления учётными записями. */
public interface UserService {
  /** Регистрируем студента и сразу выдаём ему токен доступа. */
  Api.Token register(Api.Register input);

  /** Проверяем email, пароль и активность аккаунта перед выдачей токена. */
  Api.Token login(Api.Login input);

  /** Создаём пользователя с выбранной ролью, операция доступна администратору. */
  Api.UserView create(Api.UserInput input);

  /** Изменяем учётную запись, сохраняя связанные курсы и последнего администратора. */
  Api.UserView update(long id, Api.UserInput input);

  /** Отключаем пользователя с сохранением работ и результатов обучения. */
  void delete(long id);

  /** Получаем учётную запись пользователя, выполнившего запрос. */
  Api.UserView me();

  /** Получаем пользователя по идентификатору для администратора. */
  Api.UserView get(long id);

  /** Получаем страницу пользователей без передачи паролей. */
  PageDto<Api.UserView> list(Pageable page);

  /** Получаем дополнительные сведения из собственного профиля. */
  Api.ProfileView profile();

  /** Создаём или изменяем свой профиль, сохраняя связь с пользователем. */
  Api.ProfileView saveProfile(Api.ProfileInput input);

  /** Удаляем только профиль, учётная запись пользователя сохраняется. */
  void deleteProfile();
}
