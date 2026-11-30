package ru.fa.culturalevents.organizer;

import java.time.OffsetDateTime;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * Данные сеанса: площадка, период и вместимость.
 * @param capacity вместимость
 * @param endsAt дата и время окончания
 * @param startsAt дата и время начала
 * @param venueId venue id
 */
public record OrganizerSessionRequest(
        @NotNull(message = "Выберите площадку")
        @Positive(message = "Идентификатор площадки должен быть положительным")
        Long venueId,

        @NotNull(message = "Укажите дату и время начала")
        OffsetDateTime startsAt,

        @NotNull(message = "Укажите дату и время окончания")
        OffsetDateTime endsAt,

        @Positive(message = "Вместимость должна быть положительной")
        int capacity
) {
}
