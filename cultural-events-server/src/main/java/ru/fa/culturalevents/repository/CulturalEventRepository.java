package ru.fa.culturalevents.repository;

import java.util.Optional;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.query.Param;

import ru.fa.culturalevents.domain.CulturalEvent;
import ru.fa.culturalevents.domain.EventStatus;
import jakarta.persistence.LockModeType;

/** Репозиторий мероприятий с поддержкой JPA-спецификаций каталога. */
public interface CulturalEventRepository
        extends JpaRepository<CulturalEvent, Long>, JpaSpecificationExecutor<CulturalEvent> {

    /**
     * Загружает мероприятие с категорией и организатором, если оно в нужном статусе.
     * @param id идентификатор мероприятия
     * @param status требуемый статус
     * @return найденное мероприятие
     */
    @EntityGraph(attributePaths = {"category", "organizer"})
    @Query("select e from CulturalEvent e where e.id = :id and e.status = :status")
    Optional<CulturalEvent> findDetailedByIdAndStatus(
            @Param("id") Long id,
            @Param("status") EventStatus status
    );

    /**
     * Ищет мероприятие, принадлежащее организатору.
     * @param id идентификатор мероприятия
     * @param organizerId идентификатор организатора
     * @return найденное мероприятие
     */
    @EntityGraph(attributePaths = {"category", "organizer"})
    Optional<CulturalEvent> findByIdAndOrganizerId(Long id, Long organizerId);

    /**
     * Возвращает мероприятия организатора, начиная с последних изменённых.
     * @param organizerId идентификатор организатора
     * @return мероприятия организатора
     */
    @EntityGraph(attributePaths = {"category"})
    List<CulturalEvent> findAllByOrganizerIdOrderByUpdatedAtDesc(Long organizerId);

    /**
     * Возвращает мероприятия в статусе в порядке изменения.
     * @param status статус
     * @return мероприятия
     */
    @EntityGraph(attributePaths = {"category", "organizer"})
    List<CulturalEvent> findAllByStatusOrderByUpdatedAtAsc(EventStatus status);

    /**
     * Загружает мероприятие с блокировкой строки для решения модерации.
     * @param id идентификатор мероприятия
     * @return найденное мероприятие
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @EntityGraph(attributePaths = {"category", "organizer"})
    @Query("select e from CulturalEvent e where e.id = :id")
    Optional<CulturalEvent> findByIdForModeration(@Param("id") Long id);

    /**
     * Проверяет, используется ли категория.
     * @param categoryId идентификатор категории
     * @return true, если есть мероприятия категории
     */
    boolean existsByCategoryId(Long categoryId);
}

