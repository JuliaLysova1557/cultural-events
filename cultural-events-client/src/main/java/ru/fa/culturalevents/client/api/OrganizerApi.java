package ru.fa.culturalevents.client.api;

import ru.fa.culturalevents.client.catalog.Category;
import ru.fa.culturalevents.client.organizer.OrganizerModels;
import ru.fa.culturalevents.client.organizer.Venue;

/** Клиент маршрутов кабинета организатора. */
public final class OrganizerApi {
    private final ApiClient apiClient;

    /** @param apiClient общий HTTP-клиент */
    public OrganizerApi(ApiClient apiClient) {
        this.apiClient = apiClient;
    }

    /**
     * Возвращает мероприятия организатора.
     * @return мероприятия организатора
     */
    public OrganizerModels.Summary[] events() {
        return apiClient.get("/api/organizer/events", OrganizerModels.Summary[].class, true);
    }

    /**
     * @param eventId идентификатор мероприятия
     * @return карточка мероприятия
     */
    public OrganizerModels.Detail event(Long eventId) {
        return apiClient.get("/api/organizer/events/" + eventId, OrganizerModels.Detail.class, true);
    }

    /**
     * Создаёт черновик.
     * @return созданная карточка
     */
    public OrganizerModels.Detail create(OrganizerModels.EventRequest request) {
        return apiClient.post("/api/organizer/events", request, OrganizerModels.Detail.class, true);
    }

    /**
     * Изменяет черновик.
     * @return обновлённая карточка
     */
    public OrganizerModels.Detail update(Long eventId, OrganizerModels.EventRequest request) {
        return apiClient.put("/api/organizer/events/" + eventId, request, OrganizerModels.Detail.class, true);
    }

    /**
     * Удаляет черновик.
     * @param eventId идентификатор мероприятия
     */
    public void delete(Long eventId) {
        apiClient.delete("/api/organizer/events/" + eventId, Void.class, true);
    }

    /**
     * Отправляет мероприятие на модерацию.
     * @return карточка после отправки
     */
    public OrganizerModels.Detail submit(Long eventId) {
        return apiClient.post("/api/organizer/events/" + eventId + "/submit", OrganizerModels.Detail.class, true);
    }

    /**
     * Добавляет сеанс.
     * @return созданный сеанс
     */
    public OrganizerModels.Session createSession(Long eventId, OrganizerModels.SessionRequest request) {
        return apiClient.post("/api/organizer/events/" + eventId + "/sessions", request,
                OrganizerModels.Session.class, true);
    }

    /**
     * Изменяет сеанс.
     * @return обновлённый сеанс
     */
    public OrganizerModels.Session updateSession(Long eventId, Long sessionId, OrganizerModels.SessionRequest request) {
        return apiClient.put("/api/organizer/events/" + eventId + "/sessions/" + sessionId, request,
                OrganizerModels.Session.class, true);
    }

    /** Удаляет сеанс. */
    public void deleteSession(Long eventId, Long sessionId) {
        apiClient.delete("/api/organizer/events/" + eventId + "/sessions/" + sessionId, Void.class, true);
    }

    /**
     * Возвращает категории для формы мероприятия.
     * @return категории для формы мероприятия
     */
    public Category[] categories() {
        return apiClient.get("/api/categories", Category[].class, true);
    }

    /**
     * Возвращает площадки для формы сеанса.
     * @return площадки для формы сеанса
     */
    public Venue[] venues() {
        return apiClient.get("/api/venues", Venue[].class, true);
    }

    /**
     * Возвращает статистика организатора.
     * @return статистика организатора
     */
    public OrganizerModels.Statistics statistics() {
        return apiClient.get("/api/organizer/statistics", OrganizerModels.Statistics.class, true);
    }
}
