package ru.fa.culturalevents.domain;

import java.time.OffsetDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** JPA-сущность сеанса мероприятия на конкретной площадке. */
@Entity
@Table(name = "event_sessions")
public class EventSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "event_id", nullable = false)
    private CulturalEvent event;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "venue_id", nullable = false)
    private Venue venue;

    @Column(name = "starts_at", nullable = false)
    private OffsetDateTime startsAt;

    @Column(name = "ends_at", nullable = false)
    private OffsetDateTime endsAt;

    @Column(nullable = false)
    private int capacity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private SessionStatus status = SessionStatus.SCHEDULED;

    /** Конструктор для JPA. */
    public EventSession() {
    }

    /**
     * Возвращает идентификатор записи.
     * @return идентификатор записи
     */
    public Long getId() {
        return id;
    }

    /**
     * Возвращает мероприятие сеанса.
     * @return мероприятие сеанса
     */
    public CulturalEvent getEvent() {
        return event;
    }

    /**
     * Устанавливает мероприятие сеанса.
     * @param event новое значение
     */
    public void setEvent(CulturalEvent event) {
        this.event = event;
    }

    /**
     * Возвращает площадку проведения.
     * @return площадку проведения
     */
    public Venue getVenue() {
        return venue;
    }

    /**
     * Устанавливает площадку проведения.
     * @param venue новое значение
     */
    public void setVenue(Venue venue) {
        this.venue = venue;
    }

    /**
     * Возвращает дату и время начала.
     * @return дату и время начала
     */
    public OffsetDateTime getStartsAt() {
        return startsAt;
    }

    /**
     * Устанавливает дату и время начала.
     * @param startsAt новое значение
     */
    public void setStartsAt(OffsetDateTime startsAt) {
        this.startsAt = startsAt;
    }

    /**
     * Возвращает дату и время окончания.
     * @return дату и время окончания
     */
    public OffsetDateTime getEndsAt() {
        return endsAt;
    }

    /**
     * Устанавливает дату и время окончания.
     * @param endsAt новое значение
     */
    public void setEndsAt(OffsetDateTime endsAt) {
        this.endsAt = endsAt;
    }

    /**
     * Возвращает вместимость.
     * @return вместимость
     */
    public int getCapacity() {
        return capacity;
    }

    /**
     * Устанавливает вместимость.
     * @param capacity новое значение
     */
    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }

    /**
     * Возвращает текущий статус.
     * @return текущий статус
     */
    public SessionStatus getStatus() {
        return status;
    }

    /**
     * Устанавливает текущий статус.
     * @param status новое значение
     */
    public void setStatus(SessionStatus status) {
        this.status = status;
    }
}

