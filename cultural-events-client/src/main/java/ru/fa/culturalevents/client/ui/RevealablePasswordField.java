package ru.fa.culturalevents.client.ui;

import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.Tooltip;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.SVGPath;

/** Поле пароля с кнопкой показа, которая сохраняет выделение и позицию курсора. */
public final class RevealablePasswordField extends StackPane {

    private static final String EYE = "M1 8 Q8 -2 15 8 Q8 18 1 8 Z M8 6 A2 2 0 1 0 8 10 A2 2 0 1 0 8 6";
    private static final String EYE_WITH_SLASH = """
            M1 8 Q2.2 6.2 3.8 5 M5.8 3.9 Q10.7 2 15 8 Q13.8 9.8 12.2 11
            M10.2 12.1 Q5.3 14 1 8 M6 8 A2 2 0 0 0 8 10 M2 2 L14 14
            """;

    private final PasswordField masked = new PasswordField();
    private final TextField plain = new TextField();
    private final ToggleButton toggle = new ToggleButton();
    private Selection mouseSelection;

    /** Создаёт поле пароля с кнопкой показа. */
    public RevealablePasswordField() {
        masked.getStyleClass().addAll("text-input", "password-input");
        plain.getStyleClass().addAll("text-input", "password-input");
        plain.textProperty().bindBidirectional(masked.textProperty());
        plain.promptTextProperty().bind(masked.promptTextProperty());
        plain.setVisible(false);
        plain.managedProperty().bind(plain.visibleProperty());
        masked.managedProperty().bind(masked.visibleProperty());

        SVGPath icon = new SVGPath();
        icon.getStyleClass().add("password-eye");
        icon.contentProperty().bind(Bindings.when(toggle.selectedProperty())
                .then(EYE_WITH_SLASH).otherwise(EYE));
        Tooltip tooltip = new Tooltip();
        tooltip.textProperty().bind(Bindings.when(toggle.selectedProperty())
                .then("Скрыть пароль").otherwise("Показать пароль"));
        toggle.accessibleTextProperty().bind(tooltip.textProperty());
        toggle.setTooltip(tooltip);
        toggle.setGraphic(icon);
        toggle.getStyleClass().add("password-toggle");
        toggle.addEventFilter(MouseEvent.MOUSE_PRESSED, event -> {
            if (event.getButton() == MouseButton.PRIMARY) mouseSelection = selection(currentInput());
        });
        toggle.addEventFilter(MouseEvent.MOUSE_RELEASED, event -> {
            Selection pressed = mouseSelection;
            Platform.runLater(() -> {
                if (mouseSelection == pressed) mouseSelection = null;
            });
        });
        toggle.setOnAction(event -> transferSelection());
        setAlignment(toggle, Pos.CENTER_RIGHT);
        setMargin(toggle, new Insets(0, 6, 0, 0));
        getChildren().addAll(masked, plain, toggle);
    }

    /**
     * Возвращает введённый пароль.
     * @return введённый пароль
     */
    public String getText() {
        return masked.getText();
    }

    /** @param prompt подсказка в пустом поле */
    public void setPromptText(String prompt) {
        masked.setPromptText(prompt);
    }

    /**
     * Возвращает подсказка в пустом поле.
     * @return подсказка в пустом поле
     */
    public String getPromptText() {
        return masked.getPromptText();
    }

    /** @param handler обработчик нажатия Enter */
    public void setOnAction(EventHandler<ActionEvent> handler) {
        masked.setOnAction(handler);
        plain.setOnAction(handler);
    }

    /** Переводит фокус в поле ввода. */
    public void focusInput() {
        currentInput().requestFocus();
    }

    private void transferSelection() {
        TextField previous = currentInput();
        Selection range = mouseSelection == null ? selection(previous) : mouseSelection;
        mouseSelection = null;
        TextField next = toggle.isSelected() ? plain : masked;
        next.setVisible(true);
        next.requestFocus();
        previous.setVisible(false);
        next.selectRange(range.anchor(), range.caret());
    }

    private TextField currentInput() {
        return plain.isVisible() ? plain : masked;
    }

    private static Selection selection(TextField field) {
        return new Selection(field.getAnchor(), field.getCaretPosition());
    }

    private record Selection(int anchor, int caret) { }
}
