package ru.fa.culturalevents.registration;

import java.time.OffsetDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ru.fa.culturalevents.common.ServiceException;
import ru.fa.culturalevents.domain.EventSession;
import ru.fa.culturalevents.domain.EventStatus;
import ru.fa.culturalevents.domain.Registration;
import ru.fa.culturalevents.domain.RegistrationStatus;
import ru.fa.culturalevents.domain.SessionStatus;
import ru.fa.culturalevents.domain.User;
import ru.fa.culturalevents.repository.EventSessionRepository;
import ru.fa.culturalevents.repository.RegistrationRepository;
import ru.fa.culturalevents.repository.UserRepository;

/**
 * Регистрация на сеансы с блокировкой строки сеанса, контролем вместимости и запретом дубликатов.
 */
@Service
public class RegistrationService {

    private final RegistrationRepository registrationRepository;
    private final EventSessionRepository sessionRepository;
    private final UserRepository userRepository;

    /**
     * Создаёт сервис регистраций.
     * @param registrationRepository репозиторий registration
     * @param sessionRepository репозиторий session
     * @param userRepository репозиторий user
     */
    public RegistrationService(
            RegistrationRepository registrationRepository,
            EventSessionRepository sessionRepository,
            UserRepository userRepository
    ) {
        this.registrationRepository = registrationRepository;
        this.sessionRepository = sessionRepository;
        this.userRepository = userRepository;
    }

    /**
     * Записывает пользователя на сеанс или повторно активирует отменённую запись.
     * @param userId идентификатор пользователя из токена
     * @param sessionId идентификатор сеанса
     * @return регистрация и число оставшихся мест
     * @throws ServiceException 404, если сеанса нет; 409, если сеанс недоступен, начался, заполнен или запись уже есть
     */
    @Transactional
    public RegistrationResponse register(Long userId, Long sessionId) {
        EventSession session = sessionRepository.findByIdForUpdate(sessionId)
                .orElseThrow(RegistrationService::sessionNotFound);
        validateAvailableSession(session);

        Registration registration = registrationRepository.findBySessionIdAndUserId(sessionId, userId)
                .orElse(null);
        if (registration != null && registration.getStatus() == RegistrationStatus.ACTIVE) {
            throw new ServiceException(
                    HttpStatus.CONFLICT,
                    "ALREADY_REGISTERED",
                    "Вы уже зарегистрированы на этот сеанс"
            );
        }

        long occupied = registrationRepository.countBySessionIdAndStatus(
                sessionId, RegistrationStatus.ACTIVE
        );
        if (occupied >= session.getCapacity()) {
            throw new ServiceException(
                    HttpStatus.CONFLICT,
                    "SESSION_FULL",
                    "На выбранный сеанс не осталось свободных мест"
            );
        }

        if (registration == null) {
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new ServiceException(
                            HttpStatus.UNAUTHORIZED, "USER_NOT_FOUND", "Пользователь не найден"
                    ));
            registration = new Registration();
            registration.setSession(session);
            registration.setUser(user);
        }
        registration.setStatus(RegistrationStatus.ACTIVE);
        registration.setCancelledAt(null);
        Registration saved = registrationRepository.save(registration);
        return toResponse(saved, session.getCapacity() - (int) occupied - 1);
    }

    /**
     * Отменяет собственную активную регистрацию до начала сеанса.
     * @param userId идентификатор пользователя
     * @param registrationId идентификатор регистрации
     * @return регистрация в статусе CANCELLED
     */
    @Transactional
    public RegistrationResponse cancel(Long userId, Long registrationId) {
        Registration registration = registrationRepository.findDetailedByIdAndUserId(registrationId, userId)
                .orElseThrow(() -> new ServiceException(
                        HttpStatus.NOT_FOUND, "REGISTRATION_NOT_FOUND", "Регистрация не найдена"
                ));
        EventSession session = sessionRepository.findByIdForUpdate(registration.getSession().getId())
                .orElseThrow(RegistrationService::sessionNotFound);
        if (registration.getStatus() == RegistrationStatus.CANCELLED) {
            throw new ServiceException(
                    HttpStatus.CONFLICT, "REGISTRATION_ALREADY_CANCELLED", "Регистрация уже отменена"
            );
        }
        if (!session.getStartsAt().isAfter(OffsetDateTime.now())) {
            throw new ServiceException(
                    HttpStatus.CONFLICT, "SESSION_ALREADY_STARTED", "Нельзя отменить регистрацию после начала сеанса"
            );
        }
        registration.setStatus(RegistrationStatus.CANCELLED);
        registration.setCancelledAt(OffsetDateTime.now());
        long occupied = registrationRepository.countBySessionIdAndStatus(
                session.getId(), RegistrationStatus.ACTIVE
        );
        return toResponse(registration, session.getCapacity() - (int) occupied);
    }

    /**
     * Возвращает действующие и отменённые регистрации пользователя.
     * @param userId идентификатор пользователя
     * @return список регистраций
     */
    @Transactional(readOnly = true)
    public List<RegistrationResponse> findMine(Long userId) {
        return registrationRepository.findDetailedByUserIdOrderByRegisteredAtDesc(userId).stream()
                .map(registration -> {
                    EventSession session = registration.getSession();
                    long occupied = registrationRepository.countBySessionIdAndStatus(
                            session.getId(), RegistrationStatus.ACTIVE
                    );
                    return toResponse(registration, session.getCapacity() - (int) occupied);
                })
                .toList();
    }

    private static void validateAvailableSession(EventSession session) {
        if (session.getStatus() != SessionStatus.SCHEDULED
                || session.getEvent().getStatus() != EventStatus.PUBLISHED) {
            throw new ServiceException(
                    HttpStatus.CONFLICT,
                    "SESSION_UNAVAILABLE",
                    "Регистрация на выбранный сеанс недоступна"
            );
        }
        if (!session.getStartsAt().isAfter(OffsetDateTime.now())) {
            throw new ServiceException(
                    HttpStatus.CONFLICT,
                    "SESSION_ALREADY_STARTED",
                    "Сеанс уже начался"
            );
        }
    }

    private static RegistrationResponse toResponse(Registration registration, int availableSeats) {
        EventSession session = registration.getSession();
        return new RegistrationResponse(
                registration.getId(),
                session.getEvent().getId(),
                session.getEvent().getTitle(),
                session.getId(),
                session.getStartsAt(),
                session.getEndsAt(),
                session.getVenue().getId(),
                session.getVenue().getName(),
                session.getVenue().getAddress(),
                registration.getStatus(),
                registration.getRegisteredAt(),
                registration.getCancelledAt(),
                Math.max(availableSeats, 0)
        );
    }

    private static ServiceException sessionNotFound() {
        return new ServiceException(HttpStatus.NOT_FOUND, "SESSION_NOT_FOUND", "Сеанс не найден");
    }
}
