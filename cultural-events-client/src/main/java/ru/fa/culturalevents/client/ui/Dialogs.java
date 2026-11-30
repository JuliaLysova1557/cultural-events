package ru.fa.culturalevents.client.ui;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

/** Единообразные диалоги подтверждения и сообщений. */
final class Dialogs {

    private Dialogs() {
    }

    static boolean confirm(String title, String header, String text) {
        ButtonType confirm = new ButtonType("Подтвердить", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancel = new ButtonType("Отмена", ButtonBar.ButtonData.CANCEL_CLOSE);
        Dialog<ButtonType> dialog = message(Alert.AlertType.CONFIRMATION, title, header, text, confirm, cancel);
        markSecondary(dialog, cancel);
        return dialog.showAndWait().orElse(cancel) == confirm;
    }

    /** Делает кнопку отмены или закрытия контурной, чтобы основное действие выделялось. */
    static void markSecondary(Dialog<?> dialog, ButtonType button) {
        dialog.getDialogPane().lookupButton(button).getStyleClass().add("dialog-cancel");
    }

    static void notice(Alert.AlertType type, String title, String text) {
        ButtonType close = new ButtonType("Понятно", ButtonBar.ButtonData.OK_DONE);
        message(type, title, title, text, close).showAndWait();
    }

    private static Dialog<ButtonType> message(
            Alert.AlertType type, String title, String header, String text, ButtonType... buttons
    ) {
        Dialog<ButtonType> dialog = new Dialog<>();
        Window.getWindows().stream().filter(Window::isFocused).findFirst().ifPresent(dialog::initOwner);
        dialog.setTitle(title);
        var pane = dialog.getDialogPane();
        pane.getStylesheets().add(Dialogs.class.getResource("/styles/app.css").toExternalForm());
        if (type == Alert.AlertType.WARNING) pane.getStyleClass().add("message-warning");
        if (type == Alert.AlertType.ERROR) pane.getStyleClass().add("message-error");
        pane.setPrefWidth(460);
        pane.setMinHeight(Region.USE_PREF_SIZE);
        Label heading = wrap(header, "message-heading");
        Label body = wrap(text, "message-body");
        VBox content = new VBox(14, heading, body);
        content.setMinHeight(Region.USE_PREF_SIZE);
        pane.setContent(content);
        pane.getButtonTypes().addAll(buttons);
        return dialog;
    }

    private static Label wrap(String text, String style) {
        Label label = new Label(text);
        label.setWrapText(true);
        label.setMinHeight(Region.USE_PREF_SIZE);
        label.setMaxWidth(Double.MAX_VALUE);
        label.getStyleClass().add(style);
        return label;
    }
}
