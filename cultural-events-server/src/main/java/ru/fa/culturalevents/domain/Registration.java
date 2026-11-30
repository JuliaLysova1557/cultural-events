package ru.fa.culturalevents.domain;

import java.time.OffsetDateTime;

import org.hibernate.annotations.CreationTimestamp;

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
import jakarta.persistence.UniqueConstraint;

/** JPA-сущность записи пользователя на сеанс; отмена не удаляет запись. */
@Entity
@Table(
        name = "registrations",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_registrations_session_user",
                columnNames = {"session_id", "user_id"}
        )
)
public class Registration {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id", nullable = false)
    private EventSession session;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private RegistrationStatus status = RegistrationStatus.ACTIVE;

    @CreationTimestamp
    @Column(name = "registered_at", nullable = false, updatable = false)
    private OffsetDateTime registeredAt;

    @Column(name = "cancelled_at")
    private OffsetDateTime cancelledAt;

    /** Конструктор для JPA. */
    public Registration() {
    }

    /**
     * Возвращает идентификатор записи.
     * @return идентификатор записи
     */
    public Long getId() {
        return id;
    }

    /**
     * Возвращает сеанс регистрации.
     * @return сеанс регистрации
     */
    public EventSession getSession() {
        return session;
    }

    /**
     * Устанавливает сеанс регистрации.
     * @param session новое значение
     */
    public void setSession(EventSession session) {
        this.session = session;
    }

    /**
     * Возвращает пользователя.
     * @return пользователя
     */
    public User getUser() {
        return user;
    }

    /**
     * Устанавливает пользователя.
     * @param user новое значение
     */
    public void setUser(User user) {
        this.user = user;
    }

    /**
     * Возвращает текущий статус.
     * @return текущий статус
     */
    public RegistrationStatus getStatus() {
        return status;
    }

    /**
     * Устанавливает текущий статус.
     * @param status новое значение
     */
    public void setStatus(RegistrationStatus status) {
        this.status = status;
    }

    /**
     * Возвращает дату и время записи.
     * @return дату и время записи
     */
    public OffsetDateTime getRegisteredAt() {
        return registeredAt;
    }

    /**
     * Возвращает дату и время отмены.
     * @return дату и время отмены
     */
    public OffsetDateTime getCancelledAt() {
        return cancelledAt;
    }

    /**
     * Устанавливает дату и время отмены.
     * @param cancelledAt новое значение
     */
    public void setCancelledAt(OffsetDateTime cancelledAt) {
        this.cancelledAt = cancelledAt;
    }
}
