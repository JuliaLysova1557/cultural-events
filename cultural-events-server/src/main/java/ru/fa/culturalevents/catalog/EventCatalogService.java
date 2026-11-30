package ru.fa.culturalevents.catalog;

import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.Collection;
import java.util.HashMap;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ru.fa.culturalevents.catalog.EventCatalogResponse.CategoryInfo;
import ru.fa.culturalevents.catalog.EventCatalogResponse.Detail;
import ru.fa.culturalevents.catalog.EventCatalogResponse.OrganizerInfo;
import ru.fa.culturalevents.catalog.EventCatalogResponse.SessionInfo;
import ru.fa.culturalevents.catalog.EventCatalogResponse.Summary;
import ru.fa.culturalevents.catalog.EventCatalogResponse.VenueInfo;
import ru.fa.culturalevents.common.ServiceException;
import ru.fa.culturalevents.domain.CulturalEvent;
import ru.fa.culturalevents.domain.EventSession;
import ru.fa.culturalevents.domain.EventStatus;
import ru.fa.culturalevents.repository.CulturalEventRepository;
import ru.fa.culturalevents.repository.EventSessionRepository;
import ru.fa.culturalevents.repository.RegistrationRepository;
import ru.fa.culturalevents.domain.RegistrationStatus;

/**
 * Формирование каталога опубликованных мероприятий; поле сортировки принимается только из белого списка.
 */
@Service
public class EventCatalogService {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("title", "createdAt", "ageLimit");

    private final CulturalEventRepository eventRepository;
    private final EventSessionRepository sessionRepository;
    private final RegistrationRepository registrationRepository;

    /**
     * Создаёт сервис каталога.
     * @param eventRepository репозиторий event
     * @param registrationRepository репозиторий registration
     * @param sessionRepository репозиторий session
     */
    public EventCatalogService(
            CulturalEventRepository eventRepository,
            EventSessionRepository sessionRepository,
            RegistrationRepository registrationRepository
    ) {
        this.eventRepository = eventRepository;
        this.sessionRepository = sessionRepository;
        this.registrationRepository = registrationRepository;
    }

    /**
     * Ищет опубликованные мероприятия по строке, категории и периоду.
     * @param categoryId category id
     * @param direction direction
     * @param from from
     * @param page номер страницы с нуля
     * @param query query
     * @param size размер страницы
     * @param sortBy sort by
     * @param to to
     * @return страница каталога
     * @throws ServiceException 400 при недопустимом поле сортировки или периоде
     */
    @Transactional(readOnly = true)
    public EventCatalogResponse.Page findAll(
            String query,
            Long categoryId,
            OffsetDateTime from,
            OffsetDateTime to,
            int page,
            int size,
            String sortBy,
            String direction
    ) {
        validatePeriod(from, to);
        Sort sort = buildSort(sortBy, direction);
        var eventPage = eventRepository.findAll(
                EventCatalogSpecifications.catalog(query, categoryId, from, to),
                PageRequest.of(page, size, sort)
        );

        List<Long> eventIds = eventPage.getContent().stream().map(CulturalEvent::getId).toList();
        Map<Long, EventSession> nextSessions = upcomingSessions(eventIds);
        Map<Long, Long> registrationCounts = registrationCounts(nextSessions.values());
        List<Summary> content = eventPage.getContent().stream()
                .map(event -> toSummary(
                        event,
                        nextSessions.get(event.getId()),
                        registrationCounts
                ))
                .toList();

        return new EventCatalogResponse.Page(
                content,
                eventPage.getNumber(),
                eventPage.getSize(),
                eventPage.getTotalElements(),
                eventPage.getTotalPages(),
                eventPage.isFirst(),
                eventPage.isLast()
        );
    }

    /**
     * Возвращает опубликованное мероприятие с сеансами и свободными местами.
     * @param id идентификатор мероприятия
     * @return карточка мероприятия
     * @throws ServiceException 404, если мероприятие не опубликовано
     */
    @Transactional(readOnly = true)
    public Detail findById(Long id) {
        CulturalEvent event = eventRepository.findDetailedByIdAndStatus(id, EventStatus.PUBLISHED)
                .orElseThrow(() -> new ServiceException(
                        HttpStatus.NOT_FOUND,
                        "EVENT_NOT_FOUND",
                        "Опубликованное мероприятие не найдено"
                ));
        List<EventSession> eventSessions = sessionRepository.findScheduledByEventId(id);
        Map<Long, Long> registrationCounts = registrationCounts(eventSessions);
        List<SessionInfo> sessions = eventSessions.stream()
                .map(session -> toSessionInfo(session, registrationCounts))
                .toList();
        return new Detail(
                event.getId(),
                event.getTitle(),
                event.getDescription(),
                new CategoryInfo(event.getCategory().getId(), event.getCategory().getName()),
                new OrganizerInfo(event.getOrganizer().getId(), event.getOrganizer().getFullName()),
                event.getAgeLimit(),
                sessions
        );
    }

    private Map<Long, EventSession> upcomingSessions(List<Long> eventIds) {
        if (eventIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, EventSession> result = new LinkedHashMap<>();
        sessionRepository.findUpcomingForEvents(eventIds, OffsetDateTime.now())
                .forEach(session -> result.putIfAbsent(session.getEvent().getId(), session));
        return result;
    }

    private static Summary toSummary(
            CulturalEvent event,
            EventSession nextSession,
            Map<Long, Long> registrationCounts
    ) {
        return new Summary(
                event.getId(),
                event.getTitle(),
                event.getDescription(),
                new CategoryInfo(event.getCategory().getId(), event.getCategory().getName()),
                event.getAgeLimit(),
                nextSession == null ? null : toSessionInfo(nextSession, registrationCounts)
        );
    }

    private static SessionInfo toSessionInfo(EventSession session, Map<Long, Long> registrationCounts) {
        long occupied = registrationCounts.getOrDefault(session.getId(), 0L);
        return new SessionInfo(
                session.getId(),
                session.getStartsAt(),
                session.getEndsAt(),
                session.getCapacity(),
                Math.max(session.getCapacity() - (int) occupied, 0),
                new VenueInfo(
                        session.getVenue().getId(),
                        session.getVenue().getName(),
                        session.getVenue().getAddress()
                )
        );
    }

    private Map<Long, Long> registrationCounts(Collection<EventSession> sessions) {
        List<Long> sessionIds = sessions.stream().map(EventSession::getId).toList();
        if (sessionIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, Long> result = new HashMap<>();
        registrationRepository.countBySessionsAndStatus(sessionIds, RegistrationStatus.ACTIVE)
                .forEach(count -> result.put(count.getSessionId(), count.getRegistrations()));
        return result;
    }

    private static Sort buildSort(String sortBy, String direction) {
        String normalizedSort = sortBy == null ? "title" : sortBy.strip();
        if (!ALLOWED_SORT_FIELDS.contains(normalizedSort)) {
            throw new ServiceException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_SORT_FIELD",
                    "Доступные поля сортировки: title, createdAt, ageLimit"
            );
        }
        try {
            Sort.Direction sortDirection = Sort.Direction.fromString(
                    direction == null ? "asc" : direction.toLowerCase(Locale.ROOT)
            );
            return Sort.by(sortDirection, normalizedSort).and(Sort.by("id"));
        } catch (IllegalArgumentException exception) {
            throw new ServiceException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_SORT_DIRECTION",
                    "Направление сортировки должно быть asc или desc"
            );
        }
    }

    private static void validatePeriod(OffsetDateTime from, OffsetDateTime to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new ServiceException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_DATE_PERIOD",
                    "Начало периода не может быть позже его окончания"
            );
        }
    }
}
