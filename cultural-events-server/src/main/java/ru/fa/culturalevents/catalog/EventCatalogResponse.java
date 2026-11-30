package ru.fa.culturalevents.catalog;

import java.time.OffsetDateTime;
import java.util.List;

/** Модели ответов каталога мероприятий. */
public final class EventCatalogResponse {

    private EventCatalogResponse() {
    }

    /**
     * Страница каталога.
     * @param content записи текущей страницы
     * @param first признак первой страницы
     * @param last признак последней страницы
     * @param page номер страницы с нуля
     * @param size размер страницы
     * @param totalElements общее число записей
     * @param totalPages общее число страниц
     */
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

    /**
     * Краткая карточка мероприятия в списке каталога.
     * @param ageLimit возрастное ограничение
     * @param category категория
     * @param description описание
     * @param id идентификатор записи
     * @param nextSession ближайший сеанс
     * @param title название мероприятия
     */
    public record Summary(
            Long id,
            String title,
            String description,
            CategoryInfo category,
            int ageLimit,
            SessionInfo nextSession
    ) {
    }

    /**
     * Полная карточка опубликованного мероприятия с сеансами.
     * @param ageLimit возрастное ограничение
     * @param category категория
     * @param description описание
     * @param id идентификатор записи
     * @param organizer организатор
     * @param sessions сеансы мероприятия
     * @param title название мероприятия
     */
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

    /**
     * Категория мероприятия.
     * @param id идентификатор записи
     * @param name название
     */
    public record CategoryInfo(Long id, String name) {
    }

    /**
     * Организатор мероприятия.
     * @param fullName имя пользователя
     * @param id идентификатор записи
     */
    public record OrganizerInfo(Long id, String fullName) {
    }

    /**
     * Сеанс с числом свободных мест.
     * @param availableSeats число свободных мест
     * @param capacity вместимость
     * @param endsAt дата и время окончания
     * @param id идентификатор записи
     * @param startsAt дата и время начала
     * @param venue площадка
     */
    public record SessionInfo(
            Long id,
            OffsetDateTime startsAt,
            OffsetDateTime endsAt,
            int capacity,
            int availableSeats,
            VenueInfo venue
    ) {
    }

    /**
     * Площадка сеанса.
     * @param address адрес
     * @param id идентификатор записи
     * @param name название
     */
    public record VenueInfo(Long id, String name, String address) {
    }
}
