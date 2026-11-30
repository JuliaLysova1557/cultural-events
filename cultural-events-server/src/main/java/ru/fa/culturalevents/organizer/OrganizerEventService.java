package ru.fa.culturalevents.organizer;

import java.time.OffsetDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ru.fa.culturalevents.common.ServiceException;
import ru.fa.culturalevents.domain.Category;
import ru.fa.culturalevents.domain.CulturalEvent;
import ru.fa.culturalevents.domain.EventSession;
import ru.fa.culturalevents.domain.EventStatus;
import ru.fa.culturalevents.domain.SessionStatus;
import ru.fa.culturalevents.domain.User;
import ru.fa.culturalevents.domain.Venue;
import ru.fa.culturalevents.repository.CategoryRepository;
import ru.fa.culturalevents.repository.CulturalEventRepository;
import ru.fa.culturalevents.repository.EventSessionRepository;
import ru.fa.culturalevents.repository.UserRepository;
import ru.fa.culturalevents.repository.VenueRepository;

/**
 * Работа организатора с собственными мероприятиями: изменять можно только черновик или возвращённую карточку.
 */
@Service
public class OrganizerEventService {

    private final CulturalEventRepository eventRepository;
    private final EventSessionRepository sessionRepository;
    private final CategoryRepository categoryRepository;
    private final VenueRepository venueRepository;
    private final UserRepository userRepository;

    /**
     * Создаёт сервис.
     * @param categoryRepository репозиторий category
     * @param eventRepository репозиторий event
     * @param sessionRepository репозиторий session
     * @param userRepository репозиторий user
     * @param venueRepository репозиторий venue
     */
    public OrganizerEventService(
            CulturalEventRepository eventRepository,
            EventSessionRepository sessionRepository,
            CategoryRepository categoryRepository,
            VenueRepository venueRepository,
            UserRepository userRepository
    ) {
        this.eventRepository = eventRepository;
        this.sessionRepository = sessionRepository;
        this.categoryRepository = categoryRepository;
        this.venueRepository = venueRepository;
        this.userRepository = userRepository;
    }

    /**
     * Возвращает мероприятия организатора.
     * @param organizerId идентификатор организатора
     * @return список мероприятий
     */
    @Transactional(readOnly = true)
    public List<OrganizerEventResponse.Summary> findAll(Long organizerId) {
        return eventRepository.findAllByOrganizerIdOrderByUpdatedAtDesc(organizerId).stream()
                .map(event -> new OrganizerEventResponse.Summary(
                        event.getId(), event.getTitle(), event.getCategory().getName(),
                        event.getStatus(), event.getAgeLimit(), event.getUpdatedAt()
                ))
                .toList();
    }

    /**
     * Возвращает собственное мероприятие организатора.
     * @param eventId идентификатор мероприятия
     * @param organizerId идентификатор организатора
     * @return карточка мероприятия
     * @throws ServiceException 404, если мероприятие чужое или не существует
     */
    @Transactional(readOnly = true)
    public OrganizerEventResponse.Detail findById(Long organizerId, Long eventId) {
        return toDetail(ownedEvent(organizerId, eventId));
    }

    /**
     * Создаёт черновик мероприятия.
     * @param organizerId идентификатор организатора
     * @param request данные карточки
     * @return созданный черновик
     */
    @Transactional
    public OrganizerEventResponse.Detail create(Long organizerId, OrganizerEventRequest request) {
        User organizer = userRepository.findById(organizerId)
                .orElseThrow(() -> new ServiceException(HttpStatus.UNAUTHORIZED, "USER_NOT_FOUND", "Пользователь не найден"));
        Category category = activeCategory(request.categoryId());
        CulturalEvent event = new CulturalEvent();
        apply(event, request, category);
        event.setOrganizer(organizer);
        event.setStatus(EventStatus.DRAFT);
        return toDetail(eventRepository.save(event));
    }

    /**
     * Изменяет черновик; изменённая возвращённая карточка снова становится черновиком.
     * @param eventId идентификатор мероприятия
     * @param organizerId идентификатор организатора
     * @param request request
     * @return обновлённая карточка
     */
    @Transactional
    public OrganizerEventResponse.Detail update(
            Long organizerId,
            Long eventId,
            OrganizerEventRequest request
    ) {
        CulturalEvent event = editableEvent(organizerId, eventId);
        apply(event, request, activeCategory(request.categoryId()));
        return toDetail(event);
    }

    /**
     * Удаляет черновик вместе с сеансами.
     * @param eventId идентификатор мероприятия
     * @param organizerId идентификатор организатора
     * @throws ServiceException 409, если мероприятие уже отправлено или опубликовано
     */
    @Transactional
    public void delete(Long organizerId, Long eventId) {
        CulturalEvent event = editableEvent(organizerId, eventId);
        sessionRepository.deleteAllByEventId(eventId);
        eventRepository.delete(event);
    }

    /**
     * Отправляет мероприятие на модерацию после проверки описания и наличия будущих сеансов.
     * @param eventId идентификатор мероприятия
     * @param organizerId идентификатор организатора
     * @return карточка в статусе SUBMITTED
     */
    @Transactional
    public OrganizerEventResponse.Detail submit(Long organizerId, Long eventId) {
        CulturalEvent event = editableEvent(organizerId, eventId);
        if (sessionRepository.countByEventIdAndStatus(eventId, SessionStatus.SCHEDULED) == 0) {
            throw new ServiceException(
                    HttpStatus.CONFLICT,
                    "SESSION_REQUIRED",
                    "Перед отправкой на модерацию добавьте хотя бы один сеанс"
            );
        }
        event.setStatus(EventStatus.SUBMITTED);
        return toDetail(event);
    }

    /**
     * Добавляет сеанс с проверкой площадки, периода и вместимости.
     * @param eventId идентификатор мероприятия
     * @param organizerId идентификатор организатора
     * @param request request
     * @return созданный сеанс
     */
    @Transactional
    public OrganizerEventResponse.Session createSession(
            Long organizerId,
            Long eventId,
            OrganizerSessionRequest request
    ) {
        CulturalEvent event = editableEvent(organizerId, eventId);
        Venue venue = activeVenue(request.venueId());
        validateSession(request, venue);
        EventSession session = new EventSession();
        session.setEvent(event);
        session.setVenue(venue);
        session.setStartsAt(request.startsAt());
        session.setEndsAt(request.endsAt());
        session.setCapacity(request.capacity());
        session.setStatus(SessionStatus.SCHEDULED);
        return toSession(sessionRepository.save(session));
    }

    /**
     * Изменяет сеанс редактируемого мероприятия.
     * @param eventId идентификатор мероприятия
     * @param organizerId идентификатор организатора
     * @param request request
     * @param sessionId идентификатор сеанса
     * @return обновлённый сеанс
     */
    @Transactional
    public OrganizerEventResponse.Session updateSession(
            Long organizerId,
            Long eventId,
            Long sessionId,
            OrganizerSessionRequest request
    ) {
        editableEvent(organizerId, eventId);
        EventSession session = ownedSession(eventId, sessionId);
        Venue venue = activeVenue(request.venueId());
        validateSession(request, venue);
        session.setVenue(venue);
        session.setStartsAt(request.startsAt());
        session.setEndsAt(request.endsAt());
        session.setCapacity(request.capacity());
        return toSession(session);
    }

    /**
     * Удаляет сеанс редактируемого мероприятия.
     * @param eventId идентификатор мероприятия
     * @param organizerId идентификатор организатора
     * @param sessionId идентификатор сеанса
     */
    @Transactional
    public void deleteSession(Long organizerId, Long eventId, Long sessionId) {
        editableEvent(organizerId, eventId);
        sessionRepository.delete(ownedSession(eventId, sessionId));
    }

    private OrganizerEventResponse.Detail toDetail(CulturalEvent event) {
        List<OrganizerEventResponse.Session> sessions = event.getId() == null
                ? List.of()
                : sessionRepository.findAllByEventIdOrderByStartsAtAsc(event.getId()).stream()
                        .map(OrganizerEventService::toSession)
                        .toList();
        return new OrganizerEventResponse.Detail(
                event.getId(), event.getTitle(), event.getDescription(),
                event.getCategory().getId(), event.getCategory().getName(), event.getStatus(),
                event.getAgeLimit(), event.getCreatedAt(), event.getUpdatedAt(),
                event.getModerationComment(), sessions
        );
    }

    private CulturalEvent ownedEvent(Long organizerId, Long eventId) {
        return eventRepository.findByIdAndOrganizerId(eventId, organizerId)
                .orElseThrow(() -> new ServiceException(
                        HttpStatus.NOT_FOUND, "EVENT_NOT_FOUND", "Мероприятие не найдено"
                ));
    }

    private CulturalEvent editableEvent(Long organizerId, Long eventId) {
        CulturalEvent event = ownedEvent(organizerId, eventId);
        if (event.getStatus() != EventStatus.DRAFT && event.getStatus() != EventStatus.REJECTED) {
            throw new ServiceException(
                    HttpStatus.CONFLICT,
                    "EVENT_NOT_EDITABLE",
                    "Изменять можно только черновик мероприятия"
            );
        }
        if (event.getStatus() == EventStatus.REJECTED) {
            event.setStatus(EventStatus.DRAFT);
            event.setModerationComment(null);
            event.setModeratedAt(null);
            event.setModeratedBy(null);
        }
        return event;
    }

    private EventSession ownedSession(Long eventId, Long sessionId) {
        return sessionRepository.findByIdAndEventId(sessionId, eventId)
                .orElseThrow(() -> new ServiceException(
                        HttpStatus.NOT_FOUND, "SESSION_NOT_FOUND", "Сеанс не найден"
                ));
    }

    private Category activeCategory(Long categoryId) {
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ServiceException(HttpStatus.BAD_REQUEST, "CATEGORY_NOT_FOUND", "Категория не найдена"));
        if (!category.isActive()) {
            throw new ServiceException(HttpStatus.CONFLICT, "CATEGORY_INACTIVE", "Категория недоступна");
        }
        return category;
    }

    private Venue activeVenue(Long venueId) {
        Venue venue = venueRepository.findById(venueId)
                .orElseThrow(() -> new ServiceException(HttpStatus.BAD_REQUEST, "VENUE_NOT_FOUND", "Площадка не найдена"));
        if (!venue.isActive()) {
            throw new ServiceException(HttpStatus.CONFLICT, "VENUE_INACTIVE", "Площадка недоступна");
        }
        return venue;
    }

    private static void apply(CulturalEvent event, OrganizerEventRequest request, Category category) {
        event.setTitle(normalize(request.title()));
        event.setDescription(request.description().strip());
        event.setCategory(category);
        event.setAgeLimit(request.ageLimit());
    }

    private static void validateSession(OrganizerSessionRequest request, Venue venue) {
        if (!request.endsAt().isAfter(request.startsAt())) {
            throw new ServiceException(HttpStatus.BAD_REQUEST, "INVALID_SESSION_PERIOD", "Окончание сеанса должно быть позже начала");
        }
        if (!request.startsAt().isAfter(OffsetDateTime.now())) {
            throw new ServiceException(HttpStatus.BAD_REQUEST, "SESSION_MUST_BE_FUTURE", "Сеанс должен начинаться в будущем");
        }
        if (request.capacity() > venue.getCapacity()) {
            throw new ServiceException(
                    HttpStatus.BAD_REQUEST,
                    "CAPACITY_EXCEEDS_VENUE",
                    "Вместимость сеанса не может превышать вместимость площадки"
            );
        }
    }

    private static OrganizerEventResponse.Session toSession(EventSession session) {
        return new OrganizerEventResponse.Session(
                session.getId(), session.getVenue().getId(), session.getVenue().getName(),
                session.getVenue().getAddress(), session.getStartsAt(), session.getEndsAt(),
                session.getCapacity(), session.getStatus()
        );
    }

    private static String normalize(String value) {
        return value.strip().replaceAll("\\s+", " ");
    }
}
