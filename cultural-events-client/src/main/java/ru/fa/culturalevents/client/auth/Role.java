package ru.fa.culturalevents.client.auth;

/** Роли пользователей с подписями для интерфейса. */
public enum Role {
    USER("Пользователь"),
    ORGANIZER("Организатор"),
    ADMIN("Администратор");

    private final String displayName;

    Role(String displayName) {
        this.displayName = displayName;
    }

    /**
     * Возвращает название роли на русском языке.
     * @return название роли на русском языке
     */
    public String getDisplayName() {
        return displayName;
    }
}
