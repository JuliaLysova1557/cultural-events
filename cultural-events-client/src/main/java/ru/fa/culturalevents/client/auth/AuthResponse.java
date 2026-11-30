package ru.fa.culturalevents.client.auth;

/** Ответ сервера на вход: токен и сведения о пользователе. */
public record AuthResponse(
        String accessToken,
        String tokenType,
        long expiresInSeconds,
        UserInfo user
) {
    /** Сведения о вошедшем пользователе. */
    public record UserInfo(Long id, String email, String fullName, Role role) {
    }
}
