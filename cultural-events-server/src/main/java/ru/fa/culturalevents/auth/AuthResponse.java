package ru.fa.culturalevents.auth;

import ru.fa.culturalevents.domain.RoleCode;

/**
 * Результат успешного входа: JWT, срок его действия и сведения о пользователе.
 * @param accessToken JWT доступа
 * @param expiresInSeconds срок действия токена в секундах
 * @param tokenType тип токена
 * @param user пользователь
 */
public record AuthResponse(
        String accessToken,
        String tokenType,
        long expiresInSeconds,
        UserInfo user
) {
    /**
     * Сведения о пользователе, передаваемые клиенту после входа.
     * @param email адрес электронной почты
     * @param fullName имя пользователя
     * @param id идентификатор записи
     * @param role роль пользователя
     */
    public record UserInfo(Long id, String email, String fullName, RoleCode role) {
    }
}
