package ru.fa.culturalevents.admin;

import java.time.OffsetDateTime;
import java.util.List;

import ru.fa.culturalevents.domain.EventStatus;

/** Модели ответов API модерации. */
public final class AdminModerationResponse {

    private AdminModerationResponse() {
    }

    /**
     * Краткая запись очереди модерации.
     * @param category категория
     * @param id идентификатор записи
     * @param organizer организатор
     * @param organizerId идентификатор организатора
     * @param submittedAt время отправки на модерацию
     * @param title название мероприятия
     */
    public record Summary(
            Long id,
            String title,
            String category,
            Long organizerId,
            String organizer,
            OffsetDateTime submittedAt
    ) {
    }

    /**
     * Полная карточка мероприятия на модерации с расписанием.
     * @param ageLimit возрастное ограничение
     * @param category категория
     * @param description описание
     * @param id идентификатор записи
     * @param moderatedAt дата и время решения модерации
     * @param moderationComment замечание модератора
     * @param organizer организатор
     * @param organizerId идентификатор организатора
     * @param sessions сеансы мероприятия
     * @param status статус
     * @param title название мероприятия
     */
    public record Detail(
            Long id,
            String title,
            String description,
            String category,
            Long organizerId,
            String organizer,
            EventStatus status,
            int ageLimit,
            String moderationComment,
            OffsetDateTime moderatedAt,
            List<Session> sessions
    ) {
    }

    /**
     * Сеанс мероприятия в карточке модерации.
     * @param address адрес
     * @param capacity вместимость
     * @param endsAt дата и время окончания
     * @param id идентификатор записи
     * @param startsAt дата и время начала
     * @param venue площадка
     */
    public record Session(
            Long id,
            String venue,
            String address,
            OffsetDateTime startsAt,
            OffsetDateTime endsAt,
            int capacity
    ) {
    }
}
