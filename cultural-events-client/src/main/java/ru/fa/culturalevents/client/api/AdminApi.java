package ru.fa.culturalevents.client.api;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

import ru.fa.culturalevents.client.admin.AdminModels;

/** Клиент административных маршрутов REST API. */
public final class AdminApi {
    private final ApiClient apiClient;

    /** @param apiClient общий HTTP-клиент */
    public AdminApi(ApiClient apiClient) {
        this.apiClient = apiClient;
    }

    /**
     * Возвращает очередь модерации.
     * @return очередь модерации
     */
    public AdminModels.ModerationSummary[] moderationQueue() {
        return apiClient.get("/api/admin/moderation/events", AdminModels.ModerationSummary[].class, true);
    }

    /**
     * @param eventId идентификатор мероприятия
     * @return карточка на модерации
     */
    public AdminModels.ModerationDetail moderationEvent(Long eventId) {
        return apiClient.get("/api/admin/moderation/events/" + eventId,
                AdminModels.ModerationDetail.class, true);
    }

    /**
     * Публикует мероприятие.
     * @param eventId идентификатор мероприятия
     * @return опубликованная карточка
     */
    public AdminModels.ModerationDetail approve(Long eventId) {
        return apiClient.post("/api/admin/moderation/events/" + eventId + "/approve",
                AdminModels.ModerationDetail.class, true);
    }

    /**
     * Возвращает мероприятие на доработку.
     * @param eventId идентификатор мероприятия
     * @param reason причина возврата
     * @return карточка после возврата
     */
    public AdminModels.ModerationDetail reject(Long eventId, String reason) {
        return apiClient.post("/api/admin/moderation/events/" + eventId + "/reject",
                new AdminModels.RejectRequest(reason), AdminModels.ModerationDetail.class, true);
    }

    /**
     * Ищет пользователей.
     * @param query строка поиска
     * @param page номер страницы
     * @return страница пользователей
     */
    public AdminModels.UserPage users(String query, int page) {
        String path = "/api/admin/users?page=" + page + "&size=20";
        if (query != null && !query.isBlank()) path += "&q=" + encode(query.strip());
        return apiClient.get(path, AdminModels.UserPage.class, true);
    }

    /**
     * Сохраняет роль и доступ пользователя.
     * @return обновлённые сведения
     */
    public AdminModels.UserInfo updateUser(Long userId, AdminModels.UpdateUserRequest request) {
        return apiClient.patch("/api/admin/users/" + userId, request, AdminModels.UserInfo.class, true);
    }

    /**
     * Возвращает открытые заявки на сброс пароля.
     * @return открытые заявки на сброс пароля
     */
    public AdminModels.PasswordResetRequest[] passwordResetRequests() {
        return apiClient.get("/api/admin/users/password-reset-requests",
                AdminModels.PasswordResetRequest[].class, true);
    }

    /**
     * Сбрасывает пароль по заявке.
     * @param requestId идентификатор заявки
     * @return новый пароль
     */
    public AdminModels.PasswordResetResult resetPassword(long requestId) {
        return apiClient.post("/api/admin/users/password-reset-requests/" + requestId + "/reset",
                AdminModels.PasswordResetResult.class, true);
    }

    /**
     * Возвращает все площадки.
     * @return все площадки
     */
    public AdminModels.VenueInfo[] venues() {
        return apiClient.get("/api/admin/venues", AdminModels.VenueInfo[].class, true);
    }

    /**
     * Создаёт площадку.
     * @return созданная площадка
     */
    public AdminModels.VenueInfo createVenue(AdminModels.CreateVenueRequest request) {
        return apiClient.post("/api/admin/venues", request, AdminModels.VenueInfo.class, true);
    }

    /**
     * Изменяет площадку.
     * @return обновлённая площадка
     */
    public AdminModels.VenueInfo updateVenue(Long venueId, AdminModels.CreateVenueRequest request) {
        return apiClient.put("/api/admin/venues/" + venueId, request, AdminModels.VenueInfo.class, true);
    }

    /**
     * Удаляет площадку.
     * @param venueId идентификатор площадки
     */
    public void deleteVenue(Long venueId) {
        apiClient.delete("/api/admin/venues/" + venueId, Void.class, true);
    }

    /**
     * Возвращает все категории.
     * @return все категории
     */
    public AdminModels.CategoryInfo[] categories() {
        return apiClient.get("/api/admin/categories", AdminModels.CategoryInfo[].class, true);
    }

    /**
     * Создаёт категорию.
     * @return созданная категория
     */
    public AdminModels.CategoryInfo createCategory(AdminModels.CreateCategoryRequest request) {
        return apiClient.post("/api/admin/categories", request, AdminModels.CategoryInfo.class, true);
    }

    /**
     * Изменяет категорию.
     * @return обновлённая категория
     */
    public AdminModels.CategoryInfo updateCategory(Long categoryId, AdminModels.CreateCategoryRequest request) {
        return apiClient.put("/api/admin/categories/" + categoryId, request, AdminModels.CategoryInfo.class, true);
    }

    /**
     * Удаляет категорию.
     * @param categoryId идентификатор категории
     */
    public void deleteCategory(Long categoryId) {
        apiClient.delete("/api/admin/categories/" + categoryId, Void.class, true);
    }

    /**
     * Возвращает сводная статистика системы.
     * @return сводная статистика системы
     */
    public AdminModels.AdminStatistics statistics() {
        return apiClient.get("/api/admin/statistics", AdminModels.AdminStatistics.class, true);
    }

    /**
     * Загружает журнал действий.
     * @param action фильтр по коду действия
     * @param entityType фильтр по типу записи
     * @param page номер страницы
     * @return страница журнала
     */
    public AdminModels.AuditPage audit(String action, String entityType, int page) {
        String path = "/api/admin/audit?page=" + page + "&size=30";
        if (action != null && !action.isBlank()) path += "&action=" + encode(action.strip());
        if (entityType != null && !entityType.isBlank()) path += "&entityType=" + encode(entityType.strip());
        return apiClient.get(path, AdminModels.AuditPage.class, true);
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
