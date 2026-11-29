package com.github.yuyuvu.learningplatformapp.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Настройка документации REST API и передачи JWT через Swagger. */
@Configuration
public class OpenApiConfig {
  /** Описываем приложение и добавляем кнопку для ввода токена доступа. */
  @Bean
  OpenAPI openAPI() {
    return new OpenAPI()
        .info(
            new Info()
                .title("Учебная платформа")
                .version("1.0.0")
                .description(
                    "Платформа позволяет изучать курсы, сдавать задания и тесты, отслеживать результаты обучения. Сначала выполните вход и передайте accessToken через Authorize."))
        .addServersItem(new Server().url("/"))
        .components(
            new Components()
                .addSecuritySchemes(
                    "bearerAuth",
                    new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")))
        .addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
  }

  /** Добавляем в документацию общие ошибки с тем же форматом, который возвращает приложение. */
  @Bean
  org.springdoc.core.customizers.OpenApiCustomizer errorResponses() {
    return api -> {
      io.swagger.v3.core.converter.ModelConverters.getInstance()
          .read(com.github.yuyuvu.learningplatformapp.support.ErrorDto.class)
          .forEach(api.getComponents()::addSchemas);
      api.getPaths()
          .forEach(
              (path, item) ->
                  item.readOperationsMap()
                      .forEach(
                          (method, operation) -> {
                            var responses = operation.getResponses();
                            responses.addApiResponse(
                                "400", error("Некорректные данные или параметры запроса"));
                            responses.addApiResponse("500", error("Не удалось выполнить запрос"));
                            if (!path.startsWith("/api/auth/") || path.endsWith("/login"))
                              responses.addApiResponse(
                                  "401",
                                  error("Требуется действующий токен или корректные данные входа"));
                            if (!path.startsWith("/api/auth/"))
                              responses.addApiResponse(
                                  "403", error("Недостаточно прав или нет доступа к обучению"));
                            if (path.contains("{"))
                              responses.addApiResponse("404", error("Запись не найдена"));
                            if (method != io.swagger.v3.oas.models.PathItem.HttpMethod.GET
                                && !path.endsWith("/login"))
                              responses.addApiResponse(
                                  "409", error("Операция противоречит текущему состоянию данных"));
                          }));
    };
  }

  /** Описываем содержимое ошибки через общую модель ответа. */
  private io.swagger.v3.oas.models.responses.ApiResponse error(String text) {
    return new io.swagger.v3.oas.models.responses.ApiResponse()
        .description(text)
        .content(
            new io.swagger.v3.oas.models.media.Content()
                .addMediaType(
                    "application/json",
                    new io.swagger.v3.oas.models.media.MediaType()
                        .schema(
                            new io.swagger.v3.oas.models.media.Schema<>()
                                .$ref("#/components/schemas/ErrorDto"))));
  }
}
