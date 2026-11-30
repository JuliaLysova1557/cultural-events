package ru.fa.culturalevents.repository;

import java.util.List;
import java.util.Optional;
import java.time.OffsetDateTime;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import ru.fa.culturalevents.domain.EventSession;
import ru.fa.culturalevents.domain.SessionStatus;

/** Репозиторий сеансов, включая выборку строки с блокировкой для регистрации. */
public interface EventSessionRepository extends JpaRepository<EventSession, Long> {

    /**
     * Возвращает сеансы мероприятия по времени начала.
     * @param eventId идентификатор мероприятия
     * @return сеансы
     */
    List<EventSession> findAllByEventIdOrderByStartsAtAsc(Long eventId);

    /**
     * Возвращает будущие запланированные сеансы для набора мероприятий.
     * @param eventIds event ids
     * @param from from
     * @return сеансы с площадками
     */
    @Query("""
            select s from EventSession s
            join fetch s.venue
            where s.event.id in :eventIds
              and s.status = ru.fa.culturalevents.domain.SessionStatus.SCHEDULED
              and s.startsAt >= :from
            order by s.startsAt asc
            """)
    List<EventSession> findUpcomingForEvents(
            @Param("eventIds") List<Long> eventIds,
            @Param("from") OffsetDateTime from
    );

    /**
     * Возвращает запланированные сеансы мероприятия с площадками.
     * @param eventId идентификатор мероприятия
     * @return сеансы
     */
    @Query("""
            select s from EventSession s
            join fetch s.venue
            where s.event.id = :eventId
              and s.status = ru.fa.culturalevents.domain.SessionStatus.SCHEDULED
            order by s.startsAt asc
            """)
    List<EventSession> findScheduledByEventId(@Param("eventId") Long eventId);

    /**
     * Загружает сеанс с блокировкой строки (SELECT ... FOR UPDATE) на время транзакции регистрации.
     * @param id идентификатор сеанса
     * @return найденный сеанс
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from EventSession s where s.id = :id")
    Optional<EventSession> findByIdForUpdate(@Param("id") Long id);

    /**
     * Ищет сеанс конкретного мероприятия.
     * @param id идентификатор сеанса
     * @param eventId идентификатор мероприятия
     * @return найденный сеанс
     */
    Optional<EventSession> findByIdAndEventId(Long id, Long eventId);

    /**
     * Считает сеансы мероприятия в статусе.
     * @param eventId идентификатор мероприятия
     * @param status статус сеанса
     * @return число сеансов
     */
    long countByEventIdAndStatus(Long eventId, SessionStatus status);

    /**
     * Удаляет все сеансы мероприятия.
     * @param eventId идентификатор мероприятия
     */
    void deleteAllByEventId(Long eventId);

    /**
     * Проверяет, используется ли площадка.
     * @param venueId идентификатор площадки
     * @return true, если есть сеансы на площадке
     */
    boolean existsByVenueId(Long venueId);
}

