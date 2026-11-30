package ru.fa.culturalevents.client.admin;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

import ru.fa.culturalevents.client.auth.Role;
import ru.fa.culturalevents.client.organizer.OrganizerModels;

/** Модели данных административного API на стороне клиента. */
public final class AdminModels {
    /** Открытая заявка на сброс пароля. */
    public record PasswordResetRequest(long id, String email, String fullName, OffsetDateTime requestedAt) {
    }

    /** Новый пароль, выданный сервером. */
    public record PasswordResetResult(String password) {
        /**
         * Скрывает пароль при печати объекта.
         * @return строка без пароля
         */
        @Override
        public String toString() {
            return "PasswordResetResult[password=REDACTED]";
        }
    }
    private AdminModels() {
    }

    /** Мероприятие в очереди модерации. */
    public record ModerationSummary(Long id, String title, String category, Long organizerId,
                                    String organizer, OffsetDateTime submittedAt) {
    }

    /** Карточка мероприятия на модерации. */
    public record ModerationDetail(Long id, String title, String description, String category,
                                   Long organizerId, String organizer, OrganizerModels.EventStatus status,
                                   int ageLimit, String moderationComment, OffsetDateTime moderatedAt,
                                   List<ModerationSession> sessions) {
    }

    /** Сеанс в карточке модерации. */
    public record ModerationSession(Long id, String venue, String address, OffsetDateTime startsAt,
                                    OffsetDateTime endsAt, int capacity) {
    }

    /** Причина возврата мероприятия. */
    public record RejectRequest(String reason) {
    }

    /** Страница списка пользователей. */
    public record UserPage(List<UserInfo> content, int page, int size, long totalElements, int totalPages) {
    }

    /** Сведения о пользователе. */
    public record UserInfo(Long id, String email, String fullName, Role role,
                           boolean enabled, OffsetDateTime createdAt) {
    }

    /** Новые роль и признак доступа пользователя. */
    public record UpdateUserRequest(Role role, Boolean enabled) {
    }

    /** Площадка справочника. */
    public record VenueInfo(Long id, String name, String address, int capacity) {
    }

    /** Данные формы площадки. */
    public record CreateVenueRequest(String name, String address, int capacity) {
    }

    /** Категория справочника. */
    public record CategoryInfo(Long id, String name, String description) {
    }

    /** Данные формы категории. */
    public record CreateCategoryRequest(String name, String description) {
    }

    /** Сводная статистика системы. */
    public record AdminStatistics(long users, long enabledUsers, Map<String, Long> usersByRole,
                                  long events, Map<String, Long> eventsByStatus,
                                  long activeRegistrations, Long averageMinutesUntilSession,
                                  List<PopularEvent> popularEvents) {
    }

    /** Популярное мероприятие. */
    public record PopularEvent(Long eventId, String title, long activeRegistrations) {
    }

    /** Страница журнала действий. */
    public record AuditPage(List<AuditEntry> content, int page, int size,
                            long totalElements, int totalPages) {
    }

    /** Запись журнала действий. */
    public record AuditEntry(Long id, Long relatedUserId, String relatedUserEmail, String action,
                             String entityType, Long entityId, String details, OffsetDateTime createdAt) {
    }
}
