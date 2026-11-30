package ru.fa.culturalevents.client.settings;

import java.io.IOException;
import java.nio.file.Files;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserPreferencesTest {

    @Test
    void storesWindowStateInFile() throws IOException {
        UserPreferences.saveWindow(1300, 820, 120, 60, true);

        assertTrue(Files.exists(UserPreferences.file()), "файл настроек должен быть создан");
        assertEquals(1300, UserPreferences.windowWidth().orElseThrow());
        assertEquals(820, UserPreferences.windowHeight().orElseThrow());
        assertEquals(120, UserPreferences.windowX().orElseThrow());
        assertEquals(60, UserPreferences.windowY().orElseThrow());
        assertTrue(UserPreferences.windowMaximized());
    }

    @Test
    void storesAndClearsCatalogFilters() {
        UserPreferences.saveCatalogFilters("лекция", 7L, LocalDate.of(2026, 11, 20),
                LocalDate.of(2026, 12, 31), "AGE", true);

        assertEquals("лекция", UserPreferences.catalogQuery());
        assertEquals(7L, UserPreferences.catalogCategoryId().orElseThrow());
        assertEquals(LocalDate.of(2026, 11, 20), UserPreferences.catalogFrom().orElseThrow());
        assertEquals(LocalDate.of(2026, 12, 31), UserPreferences.catalogTo().orElseThrow());
        assertEquals("AGE", UserPreferences.catalogOrder().orElseThrow());
        assertTrue(UserPreferences.catalogTableView());

        UserPreferences.saveCatalogFilters(null, null, null, null, "TITLE", false);

        assertEquals("", UserPreferences.catalogQuery());
        assertTrue(UserPreferences.catalogCategoryId().isEmpty());
        assertTrue(UserPreferences.catalogFrom().isEmpty());
        assertFalse(UserPreferences.catalogTableView());
    }
}
