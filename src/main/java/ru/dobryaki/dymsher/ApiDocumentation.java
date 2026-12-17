package ru.dobryaki.dymsher;

import io.swagger.v3.oas.models.responses.ApiResponse;

import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.*;

@Configuration
@Profile("dev")
class ApiDocumentation {
    @Bean
    OpenApiCustomizer statusCodes() {
        return spec ->
                spec.getPaths()
                        .forEach(
                                (path, item) ->
                                        item.readOperationsMap()
                                                .forEach(
                                                        (method, op) -> {
                                                            boolean open =
                                                                    java.util.Set.of(
                                                                                    "/api/points",
                                                                                    "/api/tariffs",
                                                                                    "/api/auth/login",
                                                                                    "/api/auth/register")
                                                                            .contains(path);
                                                            if (open)
                                                                op.setSecurity(java.util.List.of());
                                                            var responses = op.getResponses();
                                                            if (!open || path.endsWith("/login"))
                                                                responses.addApiResponse(
                                                                        "401",
                                                                        new ApiResponse()
                                                                                .description(
                                                                                        "Вход отклонён,"
                                                                                            + " JWT отсутствует,"
                                                                                            + " недействителен"
                                                                                            + " или отозван"));
                                                            if (!open)
                                                                responses.addApiResponse(
                                                                        "403",
                                                                        new ApiResponse()
                                                                                .description(
                                                                                        "Недостаточно"
                                                                                            + " прав"));
                                                            if (path.contains("{")
                                                                    || op.getRequestBody() != null
                                                                    || path.contains("/partner/")) {
                                                                responses.addApiResponse(
                                                                        "400",
                                                                        new ApiResponse()
                                                                                .description(
                                                                                        "Неверные"
                                                                                            + " параметры"
                                                                                            + " или лишнее"
                                                                                            + " поле"));
                                                                if (!open)
                                                                    responses.addApiResponse(
                                                                            "404",
                                                                            new ApiResponse()
                                                                                    .description(
                                                                                            "Объект"
                                                                                                + " не найден"
                                                                                                + " или недоступен"));
                                                            }
                                                            if (!method.name().equals("GET")
                                                                    && !path.endsWith("/login"))
                                                                responses.addApiResponse(
                                                                        "409",
                                                                        new ApiResponse()
                                                                                .description(
                                                                                        "Конфликт"
                                                                                            + " данных"
                                                                                            + " или состояния"));
                                                            if (path.matches(
                                                                    ".*/(login|issue|register)$"))
                                                                responses.addApiResponse(
                                                                        "429",
                                                                        new ApiResponse()
                                                                                .description(
                                                                                        "Превышен"
                                                                                            + " лимит"
                                                                                            + " попыток"));
                                                        }));
    }
}
