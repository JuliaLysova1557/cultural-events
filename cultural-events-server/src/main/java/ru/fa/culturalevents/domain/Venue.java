package ru.fa.culturalevents.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/** JPA-сущность площадки проведения. */
@Entity
@Table(
        name = "venues",
        uniqueConstraints = @UniqueConstraint(name = "uq_venues_name_address", columnNames = {"name", "address"})
)
public class Venue {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(nullable = false, length = 300)
    private String address;

    @Column(nullable = false)
    private int capacity;

    @Column(nullable = false)
    private boolean active = true;

    /** Конструктор для JPA. */
    protected Venue() {
    }

    /**
     * Создаёт площадку.
     * @param name название
     * @param address адрес
     * @param capacity максимальная вместимость
     */
    public Venue(String name, String address, int capacity) {
        this.name = name;
        this.address = address;
        this.capacity = capacity;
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
     * Возвращает адрес площадки.
     * @return адрес площадки
     */
    public String getAddress() {
        return address;
    }

    /**
     * Устанавливает адрес площадки.
     * @param address новое значение
     */
    public void setAddress(String address) {
        this.address = address;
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

