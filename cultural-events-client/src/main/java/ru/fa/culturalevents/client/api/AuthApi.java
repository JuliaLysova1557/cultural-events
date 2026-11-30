package ru.fa.culturalevents.client.api;

import ru.fa.culturalevents.client.auth.AuthResponse;

/** Клиент маршрутов аутентификации. */
public final class AuthApi {

    private final ApiClient apiClient;

    /** @param apiClient общий HTTP-клиент */
    public AuthApi(ApiClient apiClient) {
        this.apiClient = apiClient;
    }

    /**
     * Выполняет вход.
     * @param email почта
     * @param password пароль
     * @return токен и сведения о пользователе
     */
    public AuthResponse login(String email, String password) {
        return apiClient.post("/api/auth/login", new LoginRequest(email, password), AuthResponse.class, false);
    }

    /**
     * Отправляет заявку на восстановление пароля.
     * @param email почта аккаунта
     */
    public void requestPasswordReset(String email) {
        try {
            apiClient.post("/api/auth/password-reset-requests", new PasswordResetRequest(email), Void.class, false);
        } catch (ApiException error) {
            // Address validation and an accepted request have the same visible outcome.
            if (error.getStatus() != 400) throw error;
        }
    }

    /**
     * Регистрирует пользователя.
     * @return токен и сведения о пользователе
     */
    public AuthResponse register(String email, String password, String fullName) {
        return apiClient.post(
                "/api/auth/register",
                new RegisterRequest(email, password, fullName),
                AuthResponse.class,
                false
        );
    }

    private record LoginRequest(String email, String password) {
    }

    private record PasswordResetRequest(String email) {
    }

    private record RegisterRequest(String email, String password, String fullName) {
    }
}
