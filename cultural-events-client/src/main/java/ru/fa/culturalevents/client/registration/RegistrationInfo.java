package ru.fa.culturalevents.client.registration;

import java.time.OffsetDateTime;

/** Регистрация пользователя на сеанс. */
public record RegistrationInfo(
        Long id,
        Long eventId,
        String eventTitle,
        Long sessionId,
        OffsetDateTime startsAt,
        OffsetDateTime endsAt,
        Long venueId,
        String venue,
        String address,
        Status status,
        OffsetDateTime registeredAt,
        OffsetDateTime cancelledAt,
        int availableSeats
) {
    /** Состояние регистрации. */
    public enum Status {
        ACTIVE,
        CANCELLED
    }
}
