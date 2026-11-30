package ru.fa.culturalevents.client.auth;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class RoleTest {

    @Test
    void containsAllServerRoles() {
        assertArrayEquals(new Role[]{Role.USER, Role.ORGANIZER, Role.ADMIN}, Role.values());
        assertEquals("Администратор", Role.ADMIN.getDisplayName());
    }
}
