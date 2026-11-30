package ru.fa.culturalevents.client.ui;

import javafx.fxml.FXML;
import javafx.event.ActionEvent;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import ru.fa.culturalevents.client.AppContext;
import ru.fa.culturalevents.client.api.ApiException;
import ru.fa.culturalevents.client.navigation.ViewNavigator;

/** Контроллер экрана входа и формы восстановления пароля. */
public final class LoginController {

    @FXML
    private TextField emailField;
    @FXML
    private RevealablePasswordField passwordField;
    @FXML
    private Label errorLabel;
    @FXML
    private Button loginButton;

    @FXML
    private void initialize() {
        emailField.setOnAction(event -> passwordField.focusInput());
        passwordField.setOnAction(event -> login());
    }

    @FXML
    private void login() {
        String email = emailField.getText().strip();
        String password = passwordField.getText();
        if (email.isBlank() || password.isBlank()) {
            showError("Введите электронную почту и пароль");
            return;
        }
        setBusy(true);
        FxTask.run(
                () -> AppContext.authApi().login(email, password),
                response -> {
                    AppContext.session().open(response);
                    setBusy(false);
                    ViewNavigator.showDashboard();
                },
                error -> {
                    setBusy(false);
                    showError(message(error));
                }
        );
    }

    @FXML
    private void openRegistration() {
        ViewNavigator.showRegister();
    }

    @FXML
    private void openPasswordRecovery() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.initOwner(emailField.getScene().getWindow());
        dialog.setTitle("Восстановление пароля");
        dialog.setHeaderText("Восстановление пароля");
        ButtonType send = new ButtonType("Отправить заявку", ButtonBar.ButtonData.OK_DONE);
        ButtonType close = new ButtonType("Закрыть", ButtonBar.ButtonData.CANCEL_CLOSE);
        var pane = dialog.getDialogPane();
        pane.getStylesheets().add(getClass().getResource("/styles/app.css").toExternalForm());
        pane.getButtonTypes().addAll(send, close);
        Dialogs.markSecondary(dialog, close);
        pane.setPrefWidth(460);
        pane.setMinHeight(Region.USE_PREF_SIZE);

        Label hint = recoveryText("Укажите почту аккаунта для сброса пароля.");
        TextField email = new TextField(emailField.getText().strip());
        email.setPromptText("Электронная почта");
        email.setMinHeight(Region.USE_PREF_SIZE);
        VBox form = new VBox(12, hint, email);
        form.setMinHeight(Region.USE_PREF_SIZE);
        pane.setContent(form);
        Button submit = (Button) pane.lookupButton(send);
        submit.addEventFilter(ActionEvent.ACTION, event -> {
            event.consume();
            String address = email.getText().strip();
            submit.setDisable(true);
            email.setDisable(true);
            FxTask.run(() -> {
                AppContext.authApi().requestPasswordReset(address);
                return null;
            }, ignored -> {
                if (!dialog.isShowing()) return;
                dialog.close();
                showRecoveryNotice("Запрос принят",
                        "Если аккаунт с такой почтой существует, запрос отправлен администратору.");
            }, failure -> {
                if (!dialog.isShowing()) return;
                submit.setDisable(false);
                email.setDisable(false);
                showRecoveryNotice("Не удалось отправить запрос", "Попробуйте ещё раз.");
            });
        });
        dialog.show();
    }

    private void showRecoveryNotice(String header, String text) {
        Dialog<ButtonType> notice = new Dialog<>();
        notice.initOwner(emailField.getScene().getWindow());
        notice.setTitle("Восстановление пароля");
        notice.setHeaderText(header);
        var pane = notice.getDialogPane();
        pane.getStylesheets().add(getClass().getResource("/styles/app.css").toExternalForm());
        pane.setPrefWidth(460);
        pane.setMinHeight(Region.USE_PREF_SIZE);
        // Wrap the label in a layout node so DialogPane preserves its multiline height.
        pane.setContent(new VBox(recoveryText(text)));
        pane.getButtonTypes().add(new ButtonType("Понятно", ButtonBar.ButtonData.OK_DONE));
        notice.show();
    }

    private static Label recoveryText(String text) {
        Label label = new Label(text);
        label.setWrapText(true);
        label.setMinHeight(Region.USE_PREF_SIZE);
        return label;
    }

    private void setBusy(boolean busy) {
        loginButton.setDisable(busy);
        loginButton.setText(busy ? "Выполняется вход…" : "Войти в систему");
        emailField.setDisable(busy);
        passwordField.setDisable(busy);
        if (busy) {
            errorLabel.setVisible(false);
        }
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    private static String message(Throwable error) {
        return error instanceof ApiException apiException
                ? apiException.getMessage()
                : "Произошла непредвиденная ошибка";
    }
}
