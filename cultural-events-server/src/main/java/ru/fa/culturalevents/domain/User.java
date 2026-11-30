package ru.fa.culturalevents.domain;

import java.time.OffsetDateTime;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.DynamicUpdate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** JPA-сущность учётной записи пользователя. */
@Entity
@Table(name = "users")
@DynamicUpdate
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 254)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Column(name = "credential_version", nullable = false)
    private long credentialVersion;

    @Column(name = "full_name", nullable = false, length = 200)
    private String fullName;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "role_id", nullable = false)
    private Role role;

    @Column(nullable = false)
    private boolean enabled = true;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    /** Конструктор для JPA. */
    public User() {
    }

    /**
     * Возвращает идентификатор записи.
     * @return идентификатор записи
     */
    public Long getId() {
        return id;
    }

    /**
     * Возвращает адрес электронной почты.
     * @return адрес электронной почты
     */
    public String getEmail() {
        return email;
    }

    /**
     * Устанавливает адрес электронной почты.
     * @param email новое значение
     */
    public void setEmail(String email) {
        this.email = email;
    }

    /**
     * Возвращает BCrypt-хеш пароля.
     * @return BCrypt-хеш пароля
     */
    public String getPasswordHash() {
        return passwordHash;
    }

    /**
     * Устанавливает BCrypt-хеш пароля.
     * @param passwordHash новое значение
     */
    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    /**
     * Возвращает версию учётных данных для отзыва токенов.
     * @return версию учётных данных для отзыва токенов
     */
    public long getCredentialVersion() {
        return credentialVersion;
    }

    /**
     * Возвращает имя пользователя.
     * @return имя пользователя
     */
    public String getFullName() {
        return fullName;
    }

    /**
     * Устанавливает имя пользователя.
     * @param fullName новое значение
     */
    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    /**
     * Возвращает роль пользователя.
     * @return роль пользователя
     */
    public Role getRole() {
        return role;
    }

    /**
     * Устанавливает роль пользователя.
     * @param role новое значение
     */
    public void setRole(Role role) {
        this.role = role;
    }

    /**
     * Возвращает признак доступа к системе.
     * @return признак доступа к системе
     */
    public boolean isEnabled() {
        return enabled;
    }

    /**
     * Устанавливает признак доступа к системе.
     * @param enabled новое значение
     */
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    /**
     * Возвращает дату и время создания.
     * @return дату и время создания
     */
    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }
}

