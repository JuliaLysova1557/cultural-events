package ru.fa.culturalevents.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** JPA-сущность роли пользователя. */
@Entity
@Table(name = "roles")
public class Role {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, unique = true, length = 32)
    private RoleCode code;

    @Column(nullable = false, length = 100)
    private String name;

    /** Конструктор для JPA. */
    public Role() {
    }

    /**
     * Возвращает идентификатор записи.
     * @return идентификатор записи
     */
    public Long getId() {
        return id;
    }

    /**
     * Возвращает системный код.
     * @return системный код
     */
    public RoleCode getCode() {
        return code;
    }

    /**
     * Устанавливает системный код.
     * @param code новое значение
     */
    public void setCode(RoleCode code) {
        this.code = code;
    }

    /**
     * Возвращает название.
     * @return название
     */
    public String getName() {
        return name;
    }

    /**
     * Устанавливает название.
     * @param name новое значение
     */
    public void setName(String name) {
        this.name = name;
    }
}

