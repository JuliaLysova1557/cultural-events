package ru.fa.culturalevents.client.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import ru.fa.culturalevents.client.auth.AuthResponse;
import ru.fa.culturalevents.client.auth.Role;
import ru.fa.culturalevents.client.auth.SessionStore;

class ApiClientTest {

    private HttpServer server;
    private SessionStore sessionStore;
    private ApiClient apiClient;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.start();
        sessionStore = new SessionStore();
        apiClient = new ApiClient(sessionStore, "http://127.0.0.1:" + server.getAddress().getPort() + "/",
                HttpClient.newHttpClient(), new ObjectMapper().registerModule(new JavaTimeModule()));
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    void parsesSuccessfulJsonResponse() {
        server.createContext("/value", exchange -> respond(exchange, 200, "{\"name\":\"готово\"}"));

        TestResponse response = apiClient.get("/value", TestResponse.class, false);

        assertEquals("готово", response.name());
    }

    @Test
    void sendsBearerTokenForAuthenticatedRequest() {
        AtomicReference<String> authorization = new AtomicReference<>();
        server.createContext("/secure", exchange -> {
            authorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
            respond(exchange, 204, "");
        });
        sessionStore.open(new AuthResponse("test-token", "Bearer", 3600,
                new AuthResponse.UserInfo(1L, "user@example.test", "Пользователь", Role.USER)));

        assertNull(apiClient.get("/secure", Void.class, true));
        assertEquals("Bearer test-token", authorization.get());
    }

    @Test
    void parsesStructuredServerError() {
        server.createContext("/error", exchange -> respond(exchange, 422,
                "{\"code\":\"VALIDATION_ERROR\",\"message\":\"Проверьте данные\"," +
                        "\"fieldErrors\":{\"title\":\"Укажите название\"}}"));

        ApiException exception = assertThrows(ApiException.class,
                () -> apiClient.get("/error", TestResponse.class, false));

        assertEquals(422, exception.getStatus());
        assertEquals("VALIDATION_ERROR", exception.getCode());
        assertEquals("Укажите название", exception.getFieldErrors().get("title"));
    }

    @Test
    void rejectsAuthenticatedRequestWithoutSession() {
        ApiException exception = assertThrows(ApiException.class,
                () -> apiClient.get("/secure", Void.class, true));

        assertEquals(401, exception.getStatus());
        assertEquals("NO_SESSION", exception.getCode());
    }

    @Test
    void passwordRecoveryHidesAddressValidationErrors() {
        server.createContext("/api/auth/password-reset-requests",
                exchange -> respond(exchange, 400, "{}"));

        new AuthApi(apiClient).requestPasswordReset("не адрес");
    }

    @Test
    void passwordRecoveryStillReportsServiceFailures() {
        server.createContext("/api/auth/password-reset-requests",
                exchange -> respond(exchange, 503, "{}"));

        ApiException exception = assertThrows(ApiException.class,
                () -> new AuthApi(apiClient).requestPasswordReset("user@example.test"));

        assertEquals(503, exception.getStatus());
    }

    private static void respond(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(status, bytes.length == 0 ? -1 : bytes.length);
        if (bytes.length > 0) {
            exchange.getResponseBody().write(bytes);
        }
        exchange.close();
    }

    private record TestResponse(String name) {
    }
}
