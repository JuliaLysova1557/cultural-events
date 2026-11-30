package ru.fa.culturalevents.admin;

import jakarta.validation.constraints.NotNull;
import ru.fa.culturalevents.domain.RoleCode;

/**
 * Запрос на изменение роли и доступа пользователя.
 * @param enabled признак доступа к системе
 * @param role роль пользователя
 */
public record UpdateUserRequest(
        @NotNull(message = "Укажите роль") RoleCode role,
        @NotNull(message = "Укажите состояние пользователя") Boolean enabled
) {
}
