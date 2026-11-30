package ru.fa.culturalevents.client.catalog;

import java.time.OffsetDateTime;
import java.util.List;

/** Модели каталога мероприятий на стороне клиента. */
public final class EventModels {

    private EventModels() {
    }

    /** Страница каталога. */
    public record Page(
            List<Summary> content,
            int page,
            int size,
            long totalElements,
            int totalPages,
            boolean first,
            boolean last
    ) {
    }

    /** Краткая карточка мероприятия. */
    public record Summary(
            Long id,
            String title,
            String description,
            CategoryInfo category,
            int ageLimit,
            SessionInfo nextSession
    ) {
    }

    /** Полная карточка мероприятия. */
    public record Detail(
            Long id,
            String title,
            String description,
            CategoryInfo category,
            OrganizerInfo organizer,
            int ageLimit,
            List<SessionInfo> sessions
    ) {
    }

    /** Категория мероприятия. */
    public record CategoryInfo(Long id, String name) {
    }

    /** Организатор мероприятия. */
    public record OrganizerInfo(Long id, String fullName) {
    }

    /** Сеанс со свободными местами. */
    public record SessionInfo(
            Long id,
            OffsetDateTime startsAt,
            OffsetDateTime endsAt,
            int capacity,
            int availableSeats,
            VenueInfo venue
    ) {
    }

    /** Площадка сеанса. */
    public record VenueInfo(Long id, String name, String address) {
    }
}
