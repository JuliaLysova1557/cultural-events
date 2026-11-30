package ru.fa.culturalevents.client.api;

import ru.fa.culturalevents.client.registration.RegistrationInfo;

/** Клиент маршрутов регистрации на сеансы. */
public final class RegistrationApi {

    private final ApiClient apiClient;

    /** @param apiClient общий HTTP-клиент */
    public RegistrationApi(ApiClient apiClient) {
        this.apiClient = apiClient;
    }

    /**
     * Возвращает регистрации текущего пользователя.
     * @return регистрации текущего пользователя
     */
    public RegistrationInfo[] mine() {
        return apiClient.get("/api/registrations/me", RegistrationInfo[].class, true);
    }

    /**
     * Записывает на сеанс.
     * @param sessionId идентификатор сеанса
     * @return созданная регистрация
     */
    public RegistrationInfo register(Long sessionId) {
        return apiClient.post("/api/registrations/sessions/" + sessionId, RegistrationInfo.class, true);
    }

    /**
     * Отменяет регистрацию.
     * @param registrationId идентификатор регистрации
     * @return отменённая регистрация
     */
    public RegistrationInfo cancel(Long registrationId) {
        return apiClient.delete("/api/registrations/" + registrationId, RegistrationInfo.class, true);
    }
}
