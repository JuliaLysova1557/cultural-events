package ru.fa.culturalevents.client.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SessionStoreTest {

    @Test
    void keepsTokenOnlyForCurrentApplicationSession() {
        SessionStore store = new SessionStore();
        AuthResponse response = new AuthResponse(
                "jwt-token", "Bearer", 3600,
                new AuthResponse.UserInfo(1L, "user@example.com", "Иван Иванов", Role.USER)
        );

        store.open(response);
        assertEquals("jwt-token", store.accessToken());
        assertSame(response, store.current().orElseThrow());

        store.clear();
        assertTrue(store.current().isEmpty());
        assertNull(store.accessToken());
    }
}
