package ru.fa.culturalevents.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import ru.fa.culturalevents.domain.Registration;
import ru.fa.culturalevents.domain.RegistrationStatus;

/** Репозиторий регистраций с подсчётом занятых мест. */
public interface RegistrationRepository extends JpaRepository<Registration, Long> {

    /**
     * Считает регистрации сеанса в статусе.
     * @param sessionId идентификатор сеанса
     * @param status статус регистрации
     * @return число регистраций
     */
    long countBySessionIdAndStatus(Long sessionId, RegistrationStatus status);

    /**
     * Ищет запись пользователя на сеанс в любом статусе.
     * @param sessionId идентификатор сеанса
     * @param userId идентификатор пользователя
     * @return найденная регистрация
     */
    Optional<Registration> findBySessionIdAndUserId(Long sessionId, Long userId);

    /**
     * Возвращает регистрации пользователя, начиная с последних.
     * @param userId идентификатор пользователя
     * @return регистрации
     */
    List<Registration> findAllByUserIdOrderByRegisteredAtDesc(Long userId);

    /**
     * Возвращает регистрации пользователя вместе с сеансами, мероприятиями и площадками.
     * @param userId идентификатор пользователя
     * @return регистрации
     */
    @EntityGraph(attributePaths = {"session", "session.event", "session.venue"})
    List<Registration> findDetailedByUserIdOrderByRegisteredAtDesc(Long userId);

    /**
     * Загружает собственную регистрацию пользователя со связанными данными.
     * @param id идентификатор регистрации
     * @param userId идентификатор пользователя
     * @return найденная регистрация
     */
    @EntityGraph(attributePaths = {"session", "session.event", "session.venue"})
    Optional<Registration> findDetailedByIdAndUserId(Long id, Long userId);

    /**
     * Считает регистрации в статусе для набора сеансов одним запросом.
     * @param sessionIds session ids
     * @param status статус
     * @return число регистраций по сеансам
     */
    @Query("""
            select r.session.id as sessionId, count(r.id) as registrations
            from Registration r
            where r.session.id in :sessionIds and r.status = :status
            group by r.session.id
            """)
    List<SessionRegistrationCount> countBySessionsAndStatus(
            @Param("sessionIds") List<Long> sessionIds,
            @Param("status") RegistrationStatus status
    );
}

