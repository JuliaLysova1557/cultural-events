package ru.fa.culturalevents.client;

import ru.fa.culturalevents.client.api.ApiClient;
import ru.fa.culturalevents.client.api.AuthApi;
import ru.fa.culturalevents.client.api.CatalogApi;
import ru.fa.culturalevents.client.api.RegistrationApi;
import ru.fa.culturalevents.client.api.OrganizerApi;
import ru.fa.culturalevents.client.api.AdminApi;
import ru.fa.culturalevents.client.auth.SessionStore;

/** Общие объекты клиента: хранилище сессии, HTTP-клиент и API-сервисы. */
public final class AppContext {

    private static final SessionStore SESSION = new SessionStore();
    private static final ApiClient API_CLIENT = new ApiClient(SESSION);
    private static final AuthApi AUTH_API = new AuthApi(API_CLIENT);
    private static final CatalogApi CATALOG_API = new CatalogApi(API_CLIENT);
    private static final RegistrationApi REGISTRATION_API = new RegistrationApi(API_CLIENT);
    private static final OrganizerApi ORGANIZER_API = new OrganizerApi(API_CLIENT);
    private static final AdminApi ADMIN_API = new AdminApi(API_CLIENT);

    private AppContext() {
    }

    /**
     * Возвращает хранилище текущей сессии.
     * @return хранилище текущей сессии
     */
    public static SessionStore session() {
        return SESSION;
    }

    /**
     * Возвращает общий HTTP-клиент.
     * @return общий HTTP-клиент
     */
    public static ApiClient apiClient() {
        return API_CLIENT;
    }

    /**
     * Возвращает клиент аутентификации.
     * @return клиент аутентификации
     */
    public static AuthApi authApi() {
        return AUTH_API;
    }

    /**
     * Возвращает клиент каталога.
     * @return клиент каталога
     */
    public static CatalogApi catalogApi() {
        return CATALOG_API;
    }

    /**
     * Возвращает клиент регистраций.
     * @return клиент регистраций
     */
    public static RegistrationApi registrationApi() {
        return REGISTRATION_API;
    }

    /**
     * Возвращает клиент кабинета организатора.
     * @return клиент кабинета организатора
     */
    public static OrganizerApi organizerApi() {
        return ORGANIZER_API;
    }

    /**
     * Возвращает клиент административных функций.
     * @return клиент административных функций
     */
    public static AdminApi adminApi() {
        return ADMIN_API;
    }
}
