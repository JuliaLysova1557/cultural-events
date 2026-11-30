package ru.fa.culturalevents.reporting;

import java.util.List;
import java.util.Map;

/** Модели ответов статистики. */
public final class StatisticsResponse {

    private StatisticsResponse() {
    }

    /**
     * Сводная статистика системы, включая среднее время от записи до начала сеанса в минутах.
     * @param activeRegistrations active registrations
     * @param averageMinutesUntilSession average minutes until session
     * @param enabledUsers enabled users
     * @param events events
     * @param eventsByStatus events by status
     * @param popularEvents popular events
     * @param users users
     * @param usersByRole users by role
     */
    public record Admin(
            long users,
            long enabledUsers,
            Map<String, Long> usersByRole,
            long events,
            Map<String, Long> eventsByStatus,
            long activeRegistrations,
            Long averageMinutesUntilSession,
            List<PopularEvent> popularEvents
    ) {
    }

    /**
     * Статистика по мероприятиям одного организатора.
     * @param activeRegistrations active registrations
     * @param events events
     * @param eventsByStatus events by status
     * @param popularEvents popular events
     */
    public record Organizer(
            long events,
            Map<String, Long> eventsByStatus,
            long activeRegistrations,
            List<PopularEvent> popularEvents
    ) {
    }

    /**
     * Опубликованное мероприятие и число активных регистраций.
     * @param activeRegistrations active registrations
     * @param eventId идентификатор мероприятия
     * @param title название мероприятия
     */
    public record PopularEvent(
            Long eventId,
            String title,
            long activeRegistrations
    ) {
    }
}
