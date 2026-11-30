package ru.fa.culturalevents.auth;

import ru.fa.culturalevents.domain.RoleCode;

/**
 * Сведения о пользователе, которому принадлежит текущий токен.
 * @param email адрес электронной почты
 * @param fullName имя пользователя
 * @param id идентификатор записи
 * @param role роль пользователя
 */
public record CurrentUserResponse(
        Long id,
        String email,
        String fullName,
        RoleCode role
) {
}
