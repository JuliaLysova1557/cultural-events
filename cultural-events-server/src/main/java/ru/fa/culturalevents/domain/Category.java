package ru.fa.culturalevents.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** JPA-сущность категории мероприятий. */
@Entity
@Table(name = "categories")
public class Category {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 120)
    private String name;

    @Column(length = 500)
    private String description;

    @Column(nullable = false)
    private boolean active = true;

    /** Конструктор для JPA. */
    protected Category() {
    }

    /**
     * Создаёт категорию.
     * @param name название
     * @param description описание
     */
    public Category(String name, String description) {
        this.name = name;
        this.description = description;
        this.active = true;
    }

    /**
     * Возвращает идентификатор записи.
     * @return идентификатор записи
     */
    public Long getId() {
        return id;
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

    /**
     * Возвращает описание.
     * @return описание
     */
    public String getDescription() {
        return description;
    }

    /**
     * Устанавливает описание.
     * @param description новое значение
     */
    public void setDescription(String description) {
        this.description = description;
    }

    /**
     * Возвращает признак доступности записи.
     * @return признак доступности записи
     */
    public boolean isActive() {
        return active;
    }

    /**
     * Устанавливает признак доступности записи.
     * @param active новое значение
     */
    public void setActive(boolean active) {
        this.active = active;
    }
}

