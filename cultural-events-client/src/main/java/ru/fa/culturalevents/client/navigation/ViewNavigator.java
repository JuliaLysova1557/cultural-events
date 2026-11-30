package ru.fa.culturalevents.client.navigation;

import java.io.IOException;

import javafx.fxml.FXMLLoader;
import javafx.geometry.Rectangle2D;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Screen;
import javafx.stage.Stage;
import ru.fa.culturalevents.client.settings.UserPreferences;

/** Переключение экранов входа, регистрации и рабочего кабинета в главном окне. */
public final class ViewNavigator {

    private static Stage primaryStage;

    private ViewNavigator() {
    }

    /**
     * Запоминает главное окно, задаёт минимальные размеры и подписывается на его закрытие,
     * чтобы сохранить положение окна для следующего запуска.
     * @param stage главное окно
     */
    public static void initialize(Stage stage) {
        primaryStage = stage;
        primaryStage.setMinWidth(1024);
        primaryStage.setMinHeight(700);
        primaryStage.setOnHiding(event -> saveWindowState());
    }

    private static void saveWindowState() {
        if (primaryStage == null) return;
        boolean maximized = primaryStage.isMaximized();
        // В развёрнутом окне сохраняются размеры, с которыми оно будет восстановлено.
        UserPreferences.saveWindow(primaryStage.getWidth(), primaryStage.getHeight(),
                primaryStage.getX(), primaryStage.getY(), maximized);
    }

    /** Применяет сохранённые размеры и положение; при их отсутствии центрирует окно. */
    private static void applyWindowState(double defaultWidth, double defaultHeight) {
        double width = UserPreferences.windowWidth().orElse(defaultWidth);
        double height = UserPreferences.windowHeight().orElse(defaultHeight);
        primaryStage.setWidth(Math.max(primaryStage.getMinWidth(), width));
        primaryStage.setHeight(Math.max(primaryStage.getMinHeight(), height));

        var savedX = UserPreferences.windowX();
        var savedY = UserPreferences.windowY();
        if (savedX.isPresent() && savedY.isPresent() && isOnScreen(savedX.get(), savedY.get())) {
            primaryStage.setX(savedX.get());
            primaryStage.setY(savedY.get());
        } else {
            primaryStage.centerOnScreen();
        }
        primaryStage.setMaximized(UserPreferences.windowMaximized());
    }

    /** Защита от восстановления окна за пределами текущих мониторов. */
    private static boolean isOnScreen(double x, double y) {
        for (Screen screen : Screen.getScreens()) {
            Rectangle2D bounds = screen.getVisualBounds();
            if (bounds.contains(x + 40, y + 20)) return true;
        }
        return false;
    }

    /** Показывает экран входа. */
    public static void showLogin() {
        show("/fxml/login-view.fxml", "Вход — Культурные мероприятия", 1280, 800);
    }

    /** Показывает экран регистрации. */
    public static void showRegister() {
        show("/fxml/register-view.fxml", "Регистрация — Культурные мероприятия", 1280, 800);
    }

    /** Показывает кабинет текущей роли. */
    public static void showDashboard() {
        show("/fxml/dashboard-view.fxml", "Культурные мероприятия", 1440, 900);
    }

    private static void show(
            String resource,
            String title,
            double width,
            double height
    ) {
        if (primaryStage == null) {
            throw new IllegalStateException("Навигатор не инициализирован");
        }
        try {
            FXMLLoader loader = new FXMLLoader(ViewNavigator.class.getResource(resource));
            Parent root = loader.load();
            Scene scene = new Scene(root, width, height);
            scene.getStylesheets().add(ViewNavigator.class.getResource("/styles/app.css").toExternalForm());
            primaryStage.setTitle(title);
            primaryStage.setScene(scene);
            primaryStage.setResizable(true);
            if (!primaryStage.isShowing()) primaryStage.show();
            applyWindowState(width, height);
        } catch (IOException exception) {
            throw new IllegalStateException("Не удалось открыть экран " + resource, exception);
        }
    }
}
