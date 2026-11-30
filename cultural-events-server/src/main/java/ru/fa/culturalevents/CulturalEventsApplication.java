package ru.fa.culturalevents;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Точка входа серверного приложения Spring Boot. */
@SpringBootApplication
public class CulturalEventsApplication {

    /** Создаётся Spring Boot при запуске. */
    public CulturalEventsApplication() {
    }

    /**
     * Запускает сервер.
     * @param args аргументы командной строки
     */
    public static void main(String[] args) {
        SpringApplication.run(CulturalEventsApplication.class, args);
    }
}

