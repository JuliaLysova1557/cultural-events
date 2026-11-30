package ru.fa.culturalevents.common;

import java.time.OffsetDateTime;
import java.util.Map;

/**
 * Единый формат ошибки REST API: статус, код, сообщение и ошибки полей.
 * @param code системный код
 * @param message сообщение для пользователя
 * @param path путь запроса
 * @param status статус
 * @param timestamp время возникновения ошибки
 * @param fieldErrors field errors
 */
public record ApiError(
        OffsetDateTime timestamp,
        int status,
        String code,
        String message,
        String path,
        Map<String, String> fieldErrors
) {
}

