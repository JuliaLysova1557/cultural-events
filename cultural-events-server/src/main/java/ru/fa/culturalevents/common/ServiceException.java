package ru.fa.culturalevents.common;

import org.springframework.http.HttpStatus;

/** Бизнес-ошибка с HTTP-статусом и машинно-читаемым кодом. */
public class ServiceException extends RuntimeException {

    /** HTTP-статус ответа. */
    private final HttpStatus status;
    /** Машинно-читаемый код ошибки. */
    private final String code;

    /**
     * Создаёт исключение.
     * @param status HTTP-статус ответа
     * @param code код ошибки
     * @param message сообщение для пользователя
     */
    public ServiceException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    /**
     * Возвращает HTTP-статус ответа.
     * @return HTTP-статус ответа
     */
    public HttpStatus getStatus() {
        return status;
    }

    /**
     * Возвращает код ошибки.
     * @return код ошибки
     */
    public String getCode() {
        return code;
    }
}
