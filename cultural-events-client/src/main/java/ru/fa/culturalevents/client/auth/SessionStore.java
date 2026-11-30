package ru.fa.culturalevents.client.auth;

import java.util.Optional;

/** Хранит сессию пользователя только в памяти приложения. */
public final class SessionStore {

    private volatile AuthResponse session;

    /**
     * Открывает сессию после входа.
     * @param authResponse ответ сервера на вход
     */
    public void open(AuthResponse authResponse) {
        if (authResponse == null || authResponse.accessToken() == null || authResponse.user() == null) {
            throw new IllegalArgumentException("Некорректные данные авторизации");
        }
        session = authResponse;
    }

    /**
     * Возвращает текущая сессия, если пользователь вошёл.
     * @return текущая сессия, если пользователь вошёл
     */
    public Optional<AuthResponse> current() {
        return Optional.ofNullable(session);
    }

    /**
     * @return JWT текущей сессии
     * @throws IllegalStateException если пользователь не вошёл
     */
    public String accessToken() {
        AuthResponse current = session;
        return current == null ? null : current.accessToken();
    }

    /** Удаляет токен при выходе. */
    public void clear() {
        session = null;
    }
}
