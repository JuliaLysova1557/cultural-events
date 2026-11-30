package ru.fa.culturalevents.client;

import javafx.application.Application;
import javafx.stage.Stage;
import ru.fa.culturalevents.client.navigation.ViewNavigator;

/** Точка входа JavaFX-клиента. */
public class CulturalEventsClientApplication extends Application {

    /** Создаётся платформой JavaFX при запуске приложения. */
    public CulturalEventsClientApplication() {
    }

    /**
     * Открывает окно входа.
     * @param stage главное окно
     */
    @Override
    public void start(Stage stage) {
        ViewNavigator.initialize(stage);
        ViewNavigator.showLogin();
    }

    /**
     * Запускает клиент.
     * @param args аргументы командной строки
     */
    public static void main(String[] args) {
        launch(args);
    }
}
