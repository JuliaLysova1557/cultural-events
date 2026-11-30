package ru.fa.culturalevents.domain;

/** Статусы жизненного цикла мероприятия. */
public enum EventStatus {
    /** Черновик организатора. */
    DRAFT,
    /** Отправлено на модерацию. */
    SUBMITTED,
    /** Возвращено с замечанием. */
    REJECTED,
    /** Опубликовано в каталоге. */
    PUBLISHED,
    /** Отменено. */
    CANCELLED,
    /** Завершено. */
    COMPLETED
}

