package ru.fa.culturalevents.client.ui;

import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Supplier;

import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Scene;

/** Выполнение запросов вне UI-потока с возвратом результата в поток JavaFX. */
public final class FxTask {

    private FxTask() {
    }

    /**
     * Выполняет операцию в фоне и передаёт результат или ошибку в поток JavaFX.
     * @param operation фоновая операция
     * @param onSuccess обработчик результата
     * @param onFailure обработчик ошибки
     * @param <T> тип результата
     */
    public static <T> void run(
            Supplier<T> operation,
            Consumer<T> onSuccess,
            Consumer<Throwable> onFailure
    ) {
        CompletableFuture.supplyAsync(operation)
                .whenComplete((result, error) -> Platform.runLater(() -> {
                    if (error == null) {
                        onSuccess.accept(result);
                    } else {
                        Throwable cause = error.getCause() == null ? error : error.getCause();
                        onFailure.accept(cause);
                    }
                }));
    }

    /** Передаёт результат, только пока экран, начавший запрос, остаётся открытым. */
    static <T> void runFor(Node owner, Supplier<T> operation, Consumer<T> success, Consumer<Throwable> failure) {
        Scene scene = owner.getScene();
        run(operation, value -> {
            if (isCurrent(owner, scene)) success.accept(value);
        }, error -> {
            if (isCurrent(owner, scene)) failure.accept(error);
        });
    }

    private static boolean isCurrent(Node owner, Scene scene) {
        return scene != null && owner.getScene() == scene
                && scene.getWindow() != null && scene.getWindow().isShowing()
                && scene.getWindow().getScene() == scene;
    }
}
