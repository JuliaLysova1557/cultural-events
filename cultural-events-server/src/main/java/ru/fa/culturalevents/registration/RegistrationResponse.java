package ru.fa.culturalevents.registration;

import java.time.OffsetDateTime;

import ru.fa.culturalevents.domain.RegistrationStatus;

/**
 * Регистрация на сеанс с данными мероприятия и числом оставшихся мест.
 * @param address адрес
 * @param availableSeats число свободных мест
 * @param cancelledAt cancelled at
 * @param endsAt дата и время окончания
 * @param eventId идентификатор мероприятия
 * @param eventTitle event title
 * @param id идентификатор записи
 * @param registeredAt registered at
 * @param sessionId идентификатор сеанса
 * @param startsAt дата и время начала
 * @param status статус
 * @param venue площадка
 * @param venueId venue id
 */
public record RegistrationResponse(
        Long id,
        Long eventId,
        String eventTitle,
        Long sessionId,
        OffsetDateTime startsAt,
        OffsetDateTime endsAt,
        Long venueId,
        String venue,
        String address,
        RegistrationStatus status,
        OffsetDateTime registeredAt,
        OffsetDateTime cancelledAt,
        int availableSeats
) {
}
