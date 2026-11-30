package ru.fa.culturalevents.admin;

import java.time.OffsetDateTime;
import java.util.List;

import ru.fa.culturalevents.domain.RoleCode;

/** Модели ответов API управления пользователями. */
public final class AdminUserResponse {

    private AdminUserResponse() {
    }

    /**
     * Страница результатов поиска пользователей.
     * @param content записи текущей страницы
     * @param page номер страницы с нуля
     * @param size размер страницы
     * @param totalElements общее число записей
     * @param totalPages общее число страниц
     */
    public record Page(
            List<UserInfo> content,
            int page,
            int size,
            long totalElements,
            int totalPages
    ) {
    }

    /**
     * Сведения о пользователе для администратора.
     * @param createdAt дата и время создания
     * @param email адрес электронной почты
     * @param enabled признак доступа к системе
     * @param fullName имя пользователя
     * @param id идентификатор записи
     * @param role роль пользователя
     */
    public record UserInfo(
            Long id,
            String email,
            String fullName,
            RoleCode role,
            boolean enabled,
            OffsetDateTime createdAt
    ) {
    }
}
