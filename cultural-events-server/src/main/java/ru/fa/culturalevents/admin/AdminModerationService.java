package ru.fa.culturalevents.admin;

import java.time.OffsetDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ru.fa.culturalevents.common.ServiceException;
import ru.fa.culturalevents.domain.CulturalEvent;
import ru.fa.culturalevents.domain.EventStatus;
import ru.fa.culturalevents.domain.User;
import ru.fa.culturalevents.repository.CulturalEventRepository;
import ru.fa.culturalevents.repository.EventSessionRepository;
import ru.fa.culturalevents.repository.UserRepository;

/**
 * Модерация мероприятий: перевод из SUBMITTED в PUBLISHED или REJECTED с фиксацией модератора.
 */
@Service
public class AdminModerationService {

    private final CulturalEventRepository eventRepository;
    private final EventSessionRepository sessionRepository;
    private final UserRepository userRepository;

    /**
     * Создаёт сервис модерации.
     * @param eventRepository репозиторий event
     * @param sessionRepository репозиторий session
     * @param userRepository репозиторий user
     */
    public AdminModerationService(
            CulturalEventRepository eventRepository,
            EventSessionRepository sessionRepository,
            UserRepository userRepository
    ) {
        this.eventRepository = eventRepository;
        this.sessionRepository = sessionRepository;
        this.userRepository = userRepository;
    }

    /**
     * Возвращает мероприятия, ожидающие проверки, в порядке отправки.
     * @return очередь модерации
     */
    @Transactional(readOnly = true)
    public List<AdminModerationResponse.Summary> queue() {
        return eventRepository.findAllByStatusOrderByUpdatedAtAsc(EventStatus.SUBMITTED).stream()
                .map(event -> new AdminModerationResponse.Summary(
                        event.getId(), event.getTitle(), event.getCategory().getName(),
                        event.getOrganizer().getId(), event.getOrganizer().getFullName(), event.getUpdatedAt()
                ))
                .toList();
    }

    /**
     * Возвращает карточку мероприятия из очереди.
     * @param eventId идентификатор мероприятия
     * @return карточка с сеансами
     * @throws ServiceException 404, если мероприятие не на модерации
     */
    @Transactional(readOnly = true)
    public AdminModerationResponse.Detail findById(Long eventId) {
        CulturalEvent event = eventRepository.findById(eventId)
                .orElseThrow(AdminModerationService::eventNotFound);
        return toDetail(event);
    }

    /**
     * Публикует мероприятие после повторной проверки карточки и сеансов.
     * @param adminId идентификатор администратора
     * @param eventId идентификатор мероприятия
     * @return опубликованная карточка
     */
    @Transactional
    public AdminModerationResponse.Detail approve(Long adminId, Long eventId) {
        CulturalEvent event = submittedEvent(eventId);
        event.setStatus(EventStatus.PUBLISHED);
        event.setModerationComment(null);
        event.setModeratedAt(OffsetDateTime.now());
        event.setModeratedBy(admin(adminId));
        return toDetail(event);
    }

    /**
     * Возвращает мероприятие организатору с обязательным замечанием.
     * @param adminId идентификатор администратора
     * @param eventId идентификатор мероприятия
     * @param reason причина возврата
     * @return карточка в статусе REJECTED
     */
    @Transactional
    public AdminModerationResponse.Detail reject(Long adminId, Long eventId, String reason) {
        CulturalEvent event = submittedEvent(eventId);
        event.setStatus(EventStatus.REJECTED);
        event.setModerationComment(reason.strip());
        event.setModeratedAt(OffsetDateTime.now());
        event.setModeratedBy(admin(adminId));
        return toDetail(event);
    }

    private CulturalEvent submittedEvent(Long eventId) {
        CulturalEvent event = eventRepository.findByIdForModeration(eventId)
                .orElseThrow(AdminModerationService::eventNotFound);
        if (event.getStatus() != EventStatus.SUBMITTED) {
            throw new ServiceException(
                    HttpStatus.CONFLICT,
                    "EVENT_NOT_AWAITING_MODERATION",
                    "Мероприятие не находится на модерации"
            );
        }
        return event;
    }

    private User admin(Long adminId) {
        return userRepository.findById(adminId)
                .orElseThrow(() -> new ServiceException(HttpStatus.UNAUTHORIZED, "USER_NOT_FOUND", "Администратор не найден"));
    }

    private AdminModerationResponse.Detail toDetail(CulturalEvent event) {
        List<AdminModerationResponse.Session> sessions = sessionRepository
                .findAllByEventIdOrderByStartsAtAsc(event.getId()).stream()
                .map(session -> new AdminModerationResponse.Session(
                        session.getId(), session.getVenue().getName(), session.getVenue().getAddress(),
                        session.getStartsAt(), session.getEndsAt(), session.getCapacity()
                ))
                .toList();
        return new AdminModerationResponse.Detail(
                event.getId(), event.getTitle(), event.getDescription(), event.getCategory().getName(),
                event.getOrganizer().getId(), event.getOrganizer().getFullName(), event.getStatus(),
                event.getAgeLimit(), event.getModerationComment(), event.getModeratedAt(), sessions
        );
    }

    private static ServiceException eventNotFound() {
        return new ServiceException(HttpStatus.NOT_FOUND, "EVENT_NOT_FOUND", "Мероприятие не найдено");
    }
}
