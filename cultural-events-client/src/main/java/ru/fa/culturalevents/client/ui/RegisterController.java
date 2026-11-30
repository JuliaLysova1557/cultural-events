package ru.fa.culturalevents.client.ui;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import ru.fa.culturalevents.client.AppContext;
import ru.fa.culturalevents.client.api.ApiException;
import ru.fa.culturalevents.client.navigation.ViewNavigator;

/** Контроллер экрана регистрации с проверкой полей. */
public final class RegisterController {

    @FXML
    private TextField fullNameField;
    @FXML
    private TextField emailField;
    @FXML
    private RevealablePasswordField passwordField;
    @FXML
    private RevealablePasswordField repeatPasswordField;
    @FXML
    private Label errorLabel;
    @FXML
    private Button registerButton;

    @FXML
    private void register() {
        String fullName = fullNameField.getText().strip();
        String email = emailField.getText().strip();
        String password = passwordField.getText();
        if (fullName.isBlank() || email.isBlank() || password.isBlank()) {
            showError("Заполните все поля");
            return;
        }
        if (!password.equals(repeatPasswordField.getText())) {
            showError("Введённые пароли не совпадают");
            return;
        }
        setBusy(true);
        FxTask.run(
                () -> AppContext.authApi().register(email, password, fullName),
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
    private void openLogin() {
        ViewNavigator.showLogin();
    }

    private void setBusy(boolean busy) {
        registerButton.setDisable(busy);
        registerButton.setText(busy ? "Создаём аккаунт…" : "Создать аккаунт");
        fullNameField.setDisable(busy);
        emailField.setDisable(busy);
        passwordField.setDisable(busy);
        repeatPasswordField.setDisable(busy);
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
        if (error instanceof ApiException apiException) {
            if (!apiException.getFieldErrors().isEmpty()) {
                return apiException.getFieldErrors().values().iterator().next();
            }
            return apiException.getMessage();
        }
        return "Произошла непредвиденная ошибка";
    }
}
