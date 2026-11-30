package ru.fa.culturalevents.client.api;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import ru.fa.culturalevents.client.auth.SessionStore;

/**
 * HTTP-клиент REST API: JSON-сериализация, передача JWT и преобразование ошибок сервера в ApiException.
 */
public final class ApiClient {

    private final String baseUrl;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final SessionStore sessionStore;

    /**
     * Создаёт клиент; адрес сервера берётся из CULTURAL_EVENTS_API_URL.
     * @param sessionStore хранилище текущего токена
     */
    public ApiClient(SessionStore sessionStore) {
        this(sessionStore,
                System.getenv().getOrDefault("CULTURAL_EVENTS_API_URL", "http://127.0.0.1:8081"),
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build(),
                new ObjectMapper().registerModule(new JavaTimeModule()));
    }

    ApiClient(SessionStore sessionStore, String baseUrl, HttpClient httpClient, ObjectMapper objectMapper) {
        this.sessionStore = sessionStore;
        this.baseUrl = normalizeBaseUrl(baseUrl);
        this.httpClient = httpClient;
        this.objectMapper = objectMapper;
    }

    /**
     * Выполняет POST-запрос с JSON-телом.
     * @param path путь маршрута
     * @param body тело запроса
     * @param responseType тип ответа
     * @param authenticated передавать ли JWT
     * @return разобранный ответ
     * @throws ApiException при ошибке сервера или недоступности сети
     */
    public <T> T post(String path, Object body, Class<T> responseType, boolean authenticated) {
        try {
            String json = objectMapper.writeValueAsString(body);
            HttpRequest.Builder request = request(path, authenticated)
                    .header("Content-Type", "application/json; charset=UTF-8")
                    .POST(HttpRequest.BodyPublishers.ofString(json));
            return send(request.build(), responseType);
        } catch (IOException exception) {
            throw new ApiException(0, "CLIENT_SERIALIZATION_ERROR", "Не удалось подготовить запрос", Map.of());
        }
    }

    /**
     * Выполняет GET-запрос.
     * @return разобранный ответ
     * @throws ApiException при ошибке сервера или недоступности сети
     */
    public <T> T get(String path, Class<T> responseType, boolean authenticated) {
        return send(request(path, authenticated).GET().build(), responseType);
    }

    /**
     * Выполняет POST-запрос без тела.
     * @return разобранный ответ
     */
    public <T> T post(String path, Class<T> responseType, boolean authenticated) {
        HttpRequest request = request(path, authenticated)
                .POST(HttpRequest.BodyPublishers.noBody())
                .build();
        return send(request, responseType);
    }

    /**
     * Выполняет DELETE-запрос.
     * @return разобранный ответ или null
     */
    public <T> T delete(String path, Class<T> responseType, boolean authenticated) {
        return send(request(path, authenticated).DELETE().build(), responseType);
    }

    /**
     * Выполняет PUT-запрос с JSON-телом.
     * @return разобранный ответ
     */
    public <T> T put(String path, Object body, Class<T> responseType, boolean authenticated) {
        try {
            String json = objectMapper.writeValueAsString(body);
            HttpRequest request = request(path, authenticated)
                    .header("Content-Type", "application/json; charset=UTF-8")
                    .PUT(HttpRequest.BodyPublishers.ofString(json))
                    .build();
            return send(request, responseType);
        } catch (IOException exception) {
            throw new ApiException(0, "CLIENT_SERIALIZATION_ERROR", "Не удалось подготовить запрос", Map.of());
        }
    }

    /**
     * Выполняет PATCH-запрос с JSON-телом.
     * @return разобранный ответ
     */
    public <T> T patch(String path, Object body, Class<T> responseType, boolean authenticated) {
        try {
            String json = objectMapper.writeValueAsString(body);
            HttpRequest request = request(path, authenticated)
                    .header("Content-Type", "application/json; charset=UTF-8")
                    .method("PATCH", HttpRequest.BodyPublishers.ofString(json))
                    .build();
            return send(request, responseType);
        } catch (IOException exception) {
            throw new ApiException(0, "CLIENT_SERIALIZATION_ERROR", "Не удалось подготовить запрос", Map.of());
        }
    }

    private HttpRequest.Builder request(String path, boolean authenticated) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(baseUrl + path))
                .timeout(Duration.ofSeconds(15))
                .header("Accept", "application/json");
        if (authenticated) {
            String token = sessionStore.accessToken();
            if (token == null) {
                throw new ApiException(401, "NO_SESSION", "Сначала выполните вход", Map.of());
            }
            builder.header("Authorization", "Bearer " + token);
        }
        return builder;
    }

    private <T> T send(HttpRequest request, Class<T> responseType) {
        try {
            HttpResponse<String> response = httpClient.send(
                    request, HttpResponse.BodyHandlers.ofString(java.nio.charset.StandardCharsets.UTF_8)
            );
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                if (responseType == Void.class || response.body() == null || response.body().isBlank()) {
                    return null;
                }
                return objectMapper.readValue(response.body(), responseType);
            }
            throw parseError(response.statusCode(), response.body());
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new ApiException(0, "REQUEST_INTERRUPTED", "Запрос был прерван", Map.of());
        } catch (IOException exception) {
            throw new ApiException(
                    0,
                    "SERVER_UNAVAILABLE",
                    "Не удалось подключиться к серверу. Проверьте, что сервер запущен.",
                    Map.of()
            );
        }
    }

    private ApiException parseError(int status, String body) {
        try {
            JsonNode root = objectMapper.readTree(body);
            String code = root.path("code").asText("HTTP_" + status);
            String message = root.path("message").asText("Сервер вернул ошибку " + status);
            Map<String, String> fieldErrors = root.has("fieldErrors")
                    ? objectMapper.convertValue(root.get("fieldErrors"), new TypeReference<>() { })
                    : Map.of();
            return new ApiException(status, code, message, fieldErrors);
        } catch (Exception ignored) {
            return new ApiException(status, "HTTP_" + status, "Сервер вернул ошибку " + status, Map.of());
        }
    }

    private static String normalizeBaseUrl(String value) {
        String normalized = value.strip();
        return normalized.endsWith("/") ? normalized.substring(0, normalized.length() - 1) : normalized;
    }
}
