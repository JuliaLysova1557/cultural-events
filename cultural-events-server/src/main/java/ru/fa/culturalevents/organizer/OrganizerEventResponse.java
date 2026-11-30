package ru.fa.culturalevents.organizer;

import java.time.OffsetDateTime;
import java.util.List;

import ru.fa.culturalevents.domain.EventStatus;
import ru.fa.culturalevents.domain.SessionStatus;

/** Модели ответов кабинета организатора. */
public final class OrganizerEventResponse {

    private OrganizerEventResponse() {
    }

    /**
     * Мероприятие в списке организатора.
     * @param ageLimit возрастное ограничение
     * @param category категория
     * @param id идентификатор записи
     * @param status статус
     * @param title название мероприятия
     * @param updatedAt updated at
     */
    public record Summary(
            Long id,
            String title,
            String category,
            EventStatus status,
            int ageLimit,
            OffsetDateTime updatedAt
    ) {
    }

    /**
     * Карточка мероприятия организатора с сеансами и замечанием модератора.
     * @param ageLimit возрастное ограничение
     * @param category категория
     * @param categoryId category id
     * @param createdAt дата и время создания
     * @param description описание
     * @param id идентификатор записи
     * @param moderationComment замечание модератора
     * @param sessions сеансы мероприятия
     * @param status статус
     * @param title название мероприятия
     * @param updatedAt updated at
     */
    public record Detail(
            Long id,
            String title,
            String description,
            Long categoryId,
            String category,
            EventStatus status,
            int ageLimit,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt,
            String moderationComment,
            List<Session> sessions
    ) {
    }

    /**
     * Сеанс мероприятия организатора.
     * @param address адрес
     * @param capacity вместимость
     * @param endsAt дата и время окончания
     * @param id идентификатор записи
     * @param startsAt дата и время начала
     * @param status статус
     * @param venue площадка
     * @param venueId venue id
     */
    public record Session(
            Long id,
            Long venueId,
            String venue,
            String address,
            OffsetDateTime startsAt,
            OffsetDateTime endsAt,
            int capacity,
            SessionStatus status
    ) {
    }
}
