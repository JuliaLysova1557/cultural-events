package ru.fa.culturalevents.reporting;

import java.time.OffsetDateTime;
import java.util.List;

/** Модели ответов журнала действий. */
public final class AuditLogResponse {

    private AuditLogResponse() {
    }

    /**
     * Страница журнала действий.
     * @param content записи текущей страницы
     * @param page номер страницы с нуля
     * @param size размер страницы
     * @param totalElements общее число записей
     * @param totalPages общее число страниц
     */
    public record Page(
            List<Entry> content,
            int page,
            int size,
            long totalElements,
            int totalPages
    ) {
    }

    /**
     * Запись журнала: действие, объект, пользователь, время и изменения.
     * @param action action
     * @param createdAt дата и время создания
     * @param details details
     * @param entityId entity id
     * @param entityType entity type
     * @param id идентификатор записи
     * @param relatedUserEmail related user email
     * @param relatedUserId related user id
     */
    public record Entry(
            Long id,
            Long relatedUserId,
            String relatedUserEmail,
            String action,
            String entityType,
            Long entityId,
            String details,
            OffsetDateTime createdAt
    ) {
    }
}
