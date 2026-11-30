package ru.fa.culturalevents.client.ui;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

import javafx.scene.control.DatePicker;
import javafx.scene.control.TextFormatter;
import javafx.util.StringConverter;

/** Маска ввода даты ДД.ММ.ГГГГ для DatePicker с ограничением длины. */
final class DatePickerSupport {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter
            .ofPattern("dd.MM.uuuu")
            .withResolverStyle(ResolverStyle.STRICT);

    private DatePickerSupport() {
    }

    static void apply(DatePicker picker) {
        picker.setPromptText("ДД.ММ.ГГГГ");
        picker.getEditor().setPrefColumnCount(10);
        picker.getEditor().setMaxWidth(Double.MAX_VALUE);
        picker.setConverter(new StringConverter<>() {
            /**
             * Возвращает дата в формате ДД.ММ.ГГГГ.
             * @return дата в формате ДД.ММ.ГГГГ
             */
            @Override
            public String toString(LocalDate value) {
                return value == null ? "" : FORMATTER.format(value);
            }

            /**
             * Возвращает разобранная дата или null для пустого поля.
             * @return разобранная дата или null для пустого поля
             */
            @Override
            public LocalDate fromString(String text) {
                if (text == null || text.isBlank()) return null;
                try {
                    return LocalDate.parse(text.strip(), FORMATTER);
                } catch (DateTimeParseException exception) {
                    throw new IllegalArgumentException("Дата должна быть указана в формате ДД.ММ.ГГГГ", exception);
                }
            }
        });
        picker.getEditor().setTextFormatter(new TextFormatter<String>(change -> {
            String digits = change.getControlNewText().replaceAll("\\D", "");
            if (digits.length() > 8) return null;

            StringBuilder masked = new StringBuilder(digits);
            if (masked.length() > 4) masked.insert(4, '.');
            if (masked.length() > 2) masked.insert(2, '.');

            String value = masked.toString();
            change.setRange(0, change.getControlText().length());
            change.setText(value);
            change.setCaretPosition(value.length());
            change.setAnchor(value.length());
            return change;
        }));
        if (picker.getValue() != null) {
            picker.getEditor().setText(FORMATTER.format(picker.getValue()));
        }
    }
}
