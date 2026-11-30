package ru.fa.culturalevents.client.organizer;

/** Площадка для формы сеанса. */
public record Venue(Long id, String name, String address, int capacity) {
    /**
     * Возвращает название и вместимость для выпадающего списка.
     * @return название и вместимость для выпадающего списка
     */
    @Override
    public String toString() {
        return name + " (до " + capacity + " чел.)";
    }
}
