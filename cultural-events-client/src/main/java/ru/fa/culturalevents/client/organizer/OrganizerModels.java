package ru.fa.culturalevents.client.organizer;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

/** Модели кабинета организатора на стороне клиента. */
public final class OrganizerModels {
    private OrganizerModels() {
    }

    /** Статусы мероприятия. */
    public enum EventStatus { DRAFT, SUBMITTED, REJECTED, PUBLISHED, CANCELLED, COMPLETED }
    /** Статусы сеанса. */
    public enum SessionStatus { SCHEDULED, CANCELLED, COMPLETED }

    /** Мероприятие в списке организатора. */
    public record Summary(Long id, String title, String category, EventStatus status,
                          int ageLimit, OffsetDateTime updatedAt) {
    }

    /** Карточка мероприятия организатора. */
    public record Detail(Long id, String title, String description, Long categoryId, String category,
                         EventStatus status, int ageLimit, OffsetDateTime createdAt, OffsetDateTime updatedAt,
                         String moderationComment, List<Session> sessions) {
        /**
         * Возвращает true, если карточку можно изменять (черновик или возвращённая).
         * @return true, если карточку можно изменять (черновик или возвращённая)
         */
        public boolean editable() {
            return status == EventStatus.DRAFT || status == EventStatus.REJECTED;
        }
    }

    /** Сеанс мероприятия. */
    public record Session(Long id, Long venueId, String venue, String address,
                          OffsetDateTime startsAt, OffsetDateTime endsAt, int capacity,
                          SessionStatus status) {
    }

    /** Данные формы мероприятия. */
    public record EventRequest(String title, String description, Long categoryId, int ageLimit) {
    }

    /** Данные формы сеанса. */
    public record SessionRequest(Long venueId, OffsetDateTime startsAt, OffsetDateTime endsAt, int capacity) {
    }

    /** Статистика организатора. */
    public record Statistics(long events, Map<String, Long> eventsByStatus,
                             long activeRegistrations, List<PopularEvent> popularEvents) {
    }

    /** Популярное мероприятие организатора. */
    public record PopularEvent(Long eventId, String title, long activeRegistrations) {
    }
}
