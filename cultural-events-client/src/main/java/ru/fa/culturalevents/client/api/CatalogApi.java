package ru.fa.culturalevents.client.api;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import ru.fa.culturalevents.client.catalog.Category;
import ru.fa.culturalevents.client.catalog.EventModels;

/** Клиент маршрутов каталога мероприятий. */
public final class CatalogApi {

    private final ApiClient apiClient;

    /** @param apiClient общий HTTP-клиент */
    public CatalogApi(ApiClient apiClient) {
        this.apiClient = apiClient;
    }

    /**
     * Возвращает активные категории для фильтра.
     * @return активные категории для фильтра
     */
    public Category[] categories() {
        return apiClient.get("/api/categories", Category[].class, true);
    }

    /**
     * Загружает страницу каталога с сортировкой по названию.
     * @param query строка поиска по названию и описанию
     * @param category категория или null для всех
     * @param from начало периода или null
     * @param to конец периода или null
     * @param page номер страницы с нуля
     * @return страница каталога
     */
    public EventModels.Page events(
            String query,
            Category category,
            LocalDate from,
            LocalDate to,
            int page
    ) {
        return events(query, category, from, to, page, "title", "asc");
    }

    /**
     * Загружает страницу каталога опубликованных мероприятий.
     * @param query строка поиска по названию и описанию
     * @param category категория или null для всех
     * @param from начало периода или null
     * @param to конец периода или null
     * @param page номер страницы с нуля
     * @param sortBy поле сортировки: title, createdAt или ageLimit
     * @param direction направление: asc или desc
     * @return страница каталога
     */
    public EventModels.Page events(
            String query, Category category, LocalDate from, LocalDate to, int page,
            String sortBy, String direction
    ) {
        List<String> parameters = new ArrayList<>();
        if (query != null && !query.isBlank()) {
            parameters.add("q=" + encode(query.strip()));
        }
        if (category != null) {
            parameters.add("categoryId=" + category.id());
        }
        if (from != null) {
            parameters.add("from=" + encode(from.atStartOfDay(ZoneId.systemDefault()).toOffsetDateTime().toString()));
        }
        if (to != null) {
            parameters.add("to=" + encode(to.plusDays(1).atStartOfDay(ZoneId.systemDefault()).minusNanos(1)
                    .toOffsetDateTime().toString()));
        }
        parameters.add("page=" + page);
        parameters.add("size=8");
        parameters.add("sortBy=" + encode(sortBy));
        parameters.add("direction=" + encode(direction));
        return apiClient.get("/api/events?" + String.join("&", parameters), EventModels.Page.class, true);
    }

    /**
     * @param eventId идентификатор мероприятия
     * @return карточка опубликованного мероприятия
     */
    public EventModels.Detail event(Long eventId) {
        return apiClient.get("/api/events/" + eventId, EventModels.Detail.class, true);
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
