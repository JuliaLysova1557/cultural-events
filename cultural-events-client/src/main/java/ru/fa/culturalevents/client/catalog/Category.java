package ru.fa.culturalevents.client.catalog;

/** Категория мероприятий. */
public record Category(Long id, String name, String description) {
    /**
     * Возвращает название для выпадающего списка.
     * @return название для выпадающего списка
     */
    @Override
    public String toString() {
        return name;
    }
}
