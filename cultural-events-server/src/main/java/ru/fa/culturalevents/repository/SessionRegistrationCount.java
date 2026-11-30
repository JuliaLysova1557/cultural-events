package ru.fa.culturalevents.repository;

/** Проекция: число активных регистраций на сеанс. */
public interface SessionRegistrationCount {

    /**
     * Возвращает идентификатор сеанса.
     * @return идентификатор сеанса
     */
    Long getSessionId();

    /**
     * Возвращает число регистраций.
     * @return число регистраций
     */
    long getRegistrations();
}
