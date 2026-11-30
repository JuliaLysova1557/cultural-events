package ru.fa.culturalevents.client.api;

import java.util.Map;

/** Ошибка обращения к серверу с HTTP-статусом, кодом и ошибками полей. */
public class ApiException extends RuntimeException {

    private final int status;
    private final String code;
    private final Map<String, String> fieldErrors;

    /**
     * Создаёт исключение.
     * @param status HTTP-статус, 0 при недоступности сервера
     * @param code код ошибки
     * @param message сообщение для пользователя
     * @param fieldErrors ошибки отдельных полей
     */
    public ApiException(int status, String code, String message, Map<String, String> fieldErrors) {
        super(message);
        this.status = status;
        this.code = code;
        this.fieldErrors = fieldErrors == null ? Map.of() : Map.copyOf(fieldErrors);
    }

    /**
     * Возвращает HTTP-статус.
     * @return HTTP-статус
     */
    public int getStatus() {
        return status;
    }

    /**
     * Возвращает код ошибки.
     * @return код ошибки
     */
    public String getCode() {
        return code;
    }

    /**
     * Возвращает ошибки отдельных полей.
     * @return ошибки отдельных полей
     */
    public Map<String, String> getFieldErrors() {
        return fieldErrors;
    }
}
