package ru.fa.culturalevents.client.ui;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Arrays;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import ru.fa.culturalevents.client.AppContext;
import ru.fa.culturalevents.client.api.ApiException;
import ru.fa.culturalevents.client.catalog.Category;
import ru.fa.culturalevents.client.organizer.OrganizerModels;
import ru.fa.culturalevents.client.organizer.Venue;

/** Экраны организатора: мероприятия, сеансы, отправка на модерацию и статистика. */
public final class OrganizerSection {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd.MM.yyyy, HH:mm");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private final VBox content;

    /** @param content область содержимого кабинета */
    public OrganizerSection(VBox content) {
        this.content = content;
    }

    /** Показывает список мероприятий организатора. */
    public void showEvents() {
        content.getChildren().clear();
        Button create = new Button("+ Создать мероприятие");
        create.getStyleClass().add("primary-button");
        create.setMinWidth(210);
        create.setOnAction(event -> openEventForm(null));
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox heading = new HBox(12, titleBox("УПРАВЛЕНИЕ", "Мои мероприятия",
                "Создавайте программу, добавляйте сеансы и отправляйте материалы на модерацию."), spacer, create);
        heading.setAlignment(Pos.BOTTOM_LEFT);
        VBox list = new VBox(12);
        content.getChildren().addAll(heading, list);
        showLoading(list);
        FxTask.run(AppContext.organizerApi()::events,
                events -> renderEvents(list, events), error -> showError(list, error));
    }

    /** Показывает статистику организатора. */
    public void showStatistics() {
        content.getChildren().clear();
        content.getChildren().add(titleBox("АНАЛИТИКА", "Статистика организатора",
                "Сводные показатели ваших мероприятий и активных регистраций."));
        VBox body = new VBox(18);
        content.getChildren().add(body);
        showLoading(body);
        FxTask.run(AppContext.organizerApi()::statistics, statistics -> renderStatistics(body, statistics),
                error -> showError(body, error));
    }

    private void renderStatistics(VBox body, OrganizerModels.Statistics statistics) {
        body.getChildren().clear();
        FlowPane metrics = new FlowPane(14, 14);
        metrics.getChildren().addAll(metric("Мероприятия", statistics.events()),
                metric("Активные регистрации", statistics.activeRegistrations()));

        VBox statuses = new VBox(9, label("Мероприятия по статусам", "registration-title"));
        if (statistics.eventsByStatus().isEmpty()) {
            statuses.getChildren().add(label("Данных пока нет", "muted-label"));
        } else {
            statuses.getChildren().add(StatisticsChart.of("", "Мероприятий", statistics.eventsByStatus(),
                    status -> statusText(OrganizerModels.EventStatus.valueOf(status))));
            statistics.eventsByStatus().forEach((status, count) -> statuses.getChildren().add(
                    label(statusText(OrganizerModels.EventStatus.valueOf(status)) + " — " + count,
                            "statistics-row")));
        }
        statuses.getStyleClass().add("statistics-card");
        statuses.setMaxWidth(Double.MAX_VALUE);

        VBox popular = new VBox(9, label("Популярные мероприятия", "section-title"));
        if (statistics.popularEvents().isEmpty()) {
            popular.getChildren().add(label("Данных пока нет", "muted-label"));
        } else {
            popular.getChildren().add(StatisticsChart.of("", "Активных регистраций",
                    statistics.popularEvents().stream().map(OrganizerModels.PopularEvent::title).toList(),
                    statistics.popularEvents().stream()
                            .map(OrganizerModels.PopularEvent::activeRegistrations).toList()));
            statistics.popularEvents().forEach(item -> popular.getChildren().add(
                    label(item.title() + " — " + item.activeRegistrations() + " "
                                    + registrationWord(item.activeRegistrations()),
                            "statistics-row")));
        }
        body.getChildren().addAll(metrics, statuses, popular);
    }

    private void renderEvents(VBox list, OrganizerModels.Summary[] events) {
        list.getChildren().clear();
        if (events.length == 0) {
            VBox empty = emptyState("Мероприятий пока нет",
                    "Создайте первый черновик и добавьте хотя бы один сеанс.");
            Button create = new Button("Создать мероприятие");
            create.getStyleClass().add("primary-button");
            create.setOnAction(event -> openEventForm(null));
            empty.getChildren().add(create);
            list.getChildren().add(empty);
            return;
        }
        Arrays.stream(events).forEach(event -> list.getChildren().add(eventRow(event)));
    }

    private HBox eventRow(OrganizerModels.Summary event) {
        Label status = statusLabel(event.status());
        Label name = label(event.title(), "organizer-event-title");
        Label meta = label(event.category() + " • " + event.ageLimit() + "+ • обновлено "
                + format(event.updatedAt()), "muted-label");
        VBox info = new VBox(6, status, name, meta);
        HBox.setHgrow(info, Priority.ALWAYS);
        Button details = secondary("Открыть");
        details.setOnAction(action -> showEvent(event.id()));
        HBox row = new HBox(18, info, details);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("organizer-event-card");
        return row;
    }

    private void showEvent(Long eventId) {
        VBox loading = showLoading(content);
        FxTask.runFor(loading, () -> AppContext.organizerApi().event(eventId), this::renderEvent,
                error -> showError(content, error));
    }

    private void renderEvent(OrganizerModels.Detail event) {
        content.getChildren().clear();
        Button back = new Button("← К списку мероприятий");
        back.getStyleClass().add("back-button");
        back.setOnAction(action -> showEvents());

        Button edit = secondary("Редактировать");
        edit.setDisable(!event.editable());
        edit.setOnAction(action -> openEventForm(event));
        Button delete = danger("Удалить");
        delete.setDisable(!event.editable());
        delete.setOnAction(action -> deleteEvent(event));
        Button submit = new Button("Отправить на модерацию");
        submit.getStyleClass().add("primary-button");
        submit.setDisable(!event.editable() || event.sessions().isEmpty());
        submit.setOnAction(action -> submitEvent(event));
        edit.setMinWidth(Region.USE_PREF_SIZE);
        delete.setMinWidth(Region.USE_PREF_SIZE);
        submit.setMinWidth(Region.USE_PREF_SIZE);
        FlowPane actions = new FlowPane(9, 8, edit, delete, submit);

        Label eventTitle = label(event.title(), "dashboard-title");
        eventTitle.setWrapText(true);

        Label description = label(event.description(), "detail-description");
        description.setWrapText(true);
        VBox overview = new VBox(8, statusLabel(event.status()), eventTitle,
                label(event.category() + " • " + event.ageLimit() + "+", "detail-meta"), description);
        content.getChildren().addAll(back, overview);

        if (event.status() == OrganizerModels.EventStatus.REJECTED && event.moderationComment() != null) {
            VBox comment = new VBox(5, label("Комментарий модератора", "rejection-title"),
                    label(event.moderationComment(), "rejection-text"));
            comment.getStyleClass().add("rejection-box");
            content.getChildren().add(comment);
        }
        content.getChildren().add(actions);

        Button addSession = new Button("+ Добавить сеанс");
        addSession.getStyleClass().add("primary-button");
        addSession.setDisable(!event.editable());
        addSession.setOnAction(action -> openSessionForm(event, null));
        Region sessionSpacer = new Region();
        HBox.setHgrow(sessionSpacer, Priority.ALWAYS);
        HBox sessionHeading = new HBox(10, label("Расписание", "section-title"), sessionSpacer, addSession);
        sessionHeading.setAlignment(Pos.BOTTOM_LEFT);
        VBox sessions = new VBox(10);
        if (event.sessions().isEmpty()) {
            sessions.getChildren().add(emptyState("Сеансов пока нет",
                    "Добавьте сеанс, чтобы мероприятие можно было отправить на модерацию."));
        } else {
            event.sessions().forEach(session -> sessions.getChildren().add(sessionRow(event, session)));
        }
        content.getChildren().addAll(sessionHeading, sessions);
    }

    private HBox sessionRow(OrganizerModels.Detail event, OrganizerModels.Session session) {
        VBox info = new VBox(5,
                label(format(session.startsAt()) + " — " + localTime(session.endsAt()), "session-title"),
                label(session.venue() + " • " + session.address(), "muted-label"),
                label("Вместимость: " + session.capacity() + " чел.", "seats-label"));
        HBox.setHgrow(info, Priority.ALWAYS);
        Button edit = secondary("Изменить");
        edit.setDisable(!event.editable());
        edit.setOnAction(action -> openSessionForm(event, session));
        Button delete = danger("Удалить");
        delete.setDisable(!event.editable());
        delete.setOnAction(action -> deleteSession(event, session));
        HBox actions = new HBox(8, edit, delete);
        HBox row = new HBox(18, info, actions);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("session-card");
        return row;
    }

    private void openEventForm(OrganizerModels.Detail existing) {
        VBox loading = showLoading(content);
        FxTask.runFor(loading, AppContext.organizerApi()::categories, categories -> {
            Dialog<OrganizerModels.EventRequest> dialog = eventDialog(existing, categories);
            var result = dialog.showAndWait();
            if (result.isEmpty()) {
                if (existing == null) showEvents(); else renderEvent(existing);
                return;
            }
            OrganizerModels.EventRequest request = result.get();
            VBox saving = showLoading(content);
            FxTask.runFor(saving,
                    () -> existing == null ? AppContext.organizerApi().create(request)
                            : AppContext.organizerApi().update(existing.id(), request),
                    saved -> showEvent(saved.id()),
                    error -> {
                        alert(Alert.AlertType.ERROR, "Не удалось сохранить мероприятие", message(error));
                        if (existing == null) showEvents(); else showEvent(existing.id());
                    }
            );
        }, error -> showError(content, error));
    }

    private Dialog<OrganizerModels.EventRequest> eventDialog(
            OrganizerModels.Detail existing,
            Category[] categories
    ) {
        Dialog<OrganizerModels.EventRequest> dialog = new Dialog<>();
        dialog.setTitle(existing == null ? "Новое мероприятие" : "Редактирование мероприятия");
        dialog.setHeaderText(existing == null ? "Создание черновика" : "Изменение черновика");
        ButtonType save = new ButtonType("Сохранить", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancel = new ButtonType("Отмена", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().addAll(save, cancel);
        applyDialogStyle(dialog);
        Dialogs.markSecondary(dialog, cancel);

        TextField title = new TextField(existing == null ? "" : existing.title());
        title.setPromptText("Название мероприятия");
        TextArea description = new TextArea(existing == null ? "" : existing.description());
        description.setPromptText("Описание программы");
        description.setWrapText(true);
        description.setPrefRowCount(6);
        ComboBox<Category> category = new ComboBox<>();
        category.getItems().setAll(categories);
        category.setMaxWidth(Double.MAX_VALUE);
        if (existing != null) Arrays.stream(categories)
                .filter(item -> item.id().equals(existing.categoryId())).findFirst().ifPresent(category::setValue);
        TextField age = numericField(existing == null ? 0 : existing.ageLimit(), 2);

        GridPane form = formGrid();
        addRow(form, 0, "Название", title);
        addRow(form, 1, "Описание", description);
        addRow(form, 2, "Категория", category);
        addRow(form, 3, "Возрастное ограничение", age);
        dialog.getDialogPane().setContent(form);

        Node saveButton = dialog.getDialogPane().lookupButton(save);
        saveButton.addEventFilter(javafx.event.ActionEvent.ACTION, action -> {
            if (title.getText().isBlank() || title.getText().strip().length() > 200
                    || description.getText().isBlank() || description.getText().length() > 10_000
                    || category.getValue() == null || !isIntegerInRange(age, 0, 18)) {
                action.consume();
                alert(Alert.AlertType.WARNING, "Проверьте форму",
                        "Заполните название, описание и выберите категорию. Название — не более 200 символов.");
            }
        });
        dialog.setResultConverter(button -> button == save
                ? new OrganizerModels.EventRequest(title.getText().strip(), description.getText().strip(),
                        category.getValue().id(), integerValue(age)) : null);
        return dialog;
    }

    private void openSessionForm(OrganizerModels.Detail event, OrganizerModels.Session existing) {
        FxTask.runFor(content.getChildren().getFirst(), AppContext.organizerApi()::venues, venues -> {
            Dialog<OrganizerModels.SessionRequest> dialog = sessionDialog(existing, venues);
            dialog.showAndWait().ifPresent(request -> {
                VBox saving = showLoading(content);
                FxTask.runFor(saving,
                        () -> existing == null
                                ? AppContext.organizerApi().createSession(event.id(), request)
                                : AppContext.organizerApi().updateSession(event.id(), existing.id(), request),
                        ignored -> showEvent(event.id()),
                        error -> {
                            alert(Alert.AlertType.ERROR, "Не удалось сохранить сеанс", message(error));
                            showEvent(event.id());
                        }
                );
            });
        }, error -> alert(Alert.AlertType.ERROR, "Не удалось загрузить площадки", message(error)));
    }

    private Dialog<OrganizerModels.SessionRequest> sessionDialog(
            OrganizerModels.Session existing,
            Venue[] venues
    ) {
        Dialog<OrganizerModels.SessionRequest> dialog = new Dialog<>();
        dialog.setTitle(existing == null ? "Новый сеанс" : "Редактирование сеанса");
        dialog.setHeaderText("Расписание и площадка");
        ButtonType save = new ButtonType("Сохранить", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancel = new ButtonType("Отмена", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().addAll(save, cancel);
        applyDialogStyle(dialog);
        Dialogs.markSecondary(dialog, cancel);

        ComboBox<Venue> venue = new ComboBox<>();
        venue.getItems().setAll(venues);
        venue.setMaxWidth(Double.MAX_VALUE);
        DatePicker startDate = new DatePicker(existing == null ? LocalDate.now().plusDays(1) : localDate(existing.startsAt()));
        DatePickerSupport.apply(startDate);
        TextField startTime = new TextField(existing == null ? "19:00" : localTime(existing.startsAt()));
        DatePicker endDate = new DatePicker(existing == null ? LocalDate.now().plusDays(1) : localDate(existing.endsAt()));
        DatePickerSupport.apply(endDate);
        TextField endTime = new TextField(existing == null ? "21:00" : localTime(existing.endsAt()));
        TextField capacity = numericField(existing == null ? 100 : existing.capacity(), 6);
        if (existing != null) Arrays.stream(venues).filter(item -> item.id().equals(existing.venueId()))
                .findFirst().ifPresent(venue::setValue);

        GridPane form = formGrid();
        addRow(form, 0, "Площадка", venue);
        addRow(form, 1, "Дата начала", startDate);
        addRow(form, 2, "Время начала", startTime);
        addRow(form, 3, "Дата окончания", endDate);
        addRow(form, 4, "Время окончания", endTime);
        addRow(form, 5, "Вместимость", capacity);
        dialog.getDialogPane().setContent(form);

        Node saveButton = dialog.getDialogPane().lookupButton(save);
        saveButton.addEventFilter(javafx.event.ActionEvent.ACTION, action -> {
            try {
                if (venue.getValue() == null || startDate.getValue() == null || endDate.getValue() == null) {
                    throw new IllegalArgumentException();
                }
                OffsetDateTime starts = atOffset(startDate.getValue(), parseTime(startTime.getText()));
                OffsetDateTime ends = atOffset(endDate.getValue(), parseTime(endTime.getText()));
                if (!starts.isAfter(OffsetDateTime.now()) || !ends.isAfter(starts)
                        || integerValue(capacity) < 1 || integerValue(capacity) > venue.getValue().capacity()) {
                    throw new IllegalArgumentException();
                }
            } catch (RuntimeException exception) {
                action.consume();
                alert(Alert.AlertType.WARNING, "Проверьте сеанс",
                        "Выберите площадку, укажите будущее время в формате ЧЧ:ММ, корректный период и вместимость не выше лимита площадки.");
            }
        });
        dialog.setResultConverter(button -> button == save
                ? new OrganizerModels.SessionRequest(venue.getValue().id(),
                        atOffset(startDate.getValue(), parseTime(startTime.getText())),
                        atOffset(endDate.getValue(), parseTime(endTime.getText())), integerValue(capacity)) : null);
        return dialog;
    }

    private static TextField numericField(int value, int maxLength) {
        TextField field = new TextField(Integer.toString(value));
        field.setTextFormatter(new TextFormatter<String>(change ->
                change.getControlNewText().matches("\\d{0," + maxLength + "}") ? change : null));
        field.getStyleClass().add("numeric-field");
        return field;
    }

    private static int integerValue(TextField field) {
        if (field.getText() == null || field.getText().isBlank()) throw new IllegalArgumentException();
        return Integer.parseInt(field.getText());
    }

    private static boolean isIntegerInRange(TextField field, int minimum, int maximum) {
        try {
            int value = integerValue(field);
            return value >= minimum && value <= maximum;
        } catch (RuntimeException exception) {
            return false;
        }
    }

    private void submitEvent(OrganizerModels.Detail event) {
        if (!confirmed("Отправить мероприятие на модерацию?",
                "После отправки редактирование будет недоступно до решения администратора.")) return;
        FxTask.runFor(content.getChildren().getFirst(),
                () -> AppContext.organizerApi().submit(event.id()), saved -> showEvent(saved.id()),
                error -> alert(Alert.AlertType.ERROR, "Не удалось отправить мероприятие", message(error)));
    }

    private void deleteEvent(OrganizerModels.Detail event) {
        if (!confirmed("Удалить мероприятие «" + event.title() + "»?",
                "Черновик и все его сеансы будут удалены без возможности восстановления.")) return;
        FxTask.runFor(content.getChildren().getFirst(),
                () -> { AppContext.organizerApi().delete(event.id()); return null; }, ignored -> showEvents(),
                error -> alert(Alert.AlertType.ERROR, "Не удалось удалить мероприятие", message(error)));
    }

    private void deleteSession(OrganizerModels.Detail event, OrganizerModels.Session session) {
        if (!confirmed("Удалить сеанс " + format(session.startsAt()) + "?", "Это действие нельзя отменить.")) return;
        FxTask.runFor(content.getChildren().getFirst(),
                () -> { AppContext.organizerApi().deleteSession(event.id(), session.id()); return null; },
                ignored -> showEvent(event.id()),
                error -> alert(Alert.AlertType.ERROR, "Не удалось удалить сеанс", message(error)));
    }

    private static VBox titleBox(String eyebrow, String title, String description) {
        Label details = label(description, "dashboard-description");
        details.setWrapText(true);
        return new VBox(8, label(eyebrow, "eyebrow"), label(title, "dashboard-title"), details);
    }

    private static VBox metric(String title, long value) {
        Label titleLabel = label(title, "metric-label");
        titleLabel.setWrapText(true);
        titleLabel.setPrefWidth(155);
        VBox card = new VBox(6, label(Long.toString(value), "metric-value"), titleLabel);
        card.getStyleClass().add("metric-card");
        card.setPrefWidth(190);
        return card;
    }

    private static GridPane formGrid() {
        GridPane form = new GridPane();
        form.setHgap(14); form.setVgap(12); form.setPadding(new Insets(4));
        return form;
    }

    private static void addRow(GridPane form, int row, String title, Node control) {
        Label label = label(title, "field-label");
        label.setMinWidth(165);
        if (control instanceof Region region) region.setMaxWidth(Double.MAX_VALUE);
        form.add(label, 0, row); form.add(control, 1, row);
        GridPane.setHgrow(control, Priority.ALWAYS);
    }

    private static void applyDialogStyle(Dialog<?> dialog) {
        dialog.getDialogPane().getStylesheets().add(
                OrganizerSection.class.getResource("/styles/app.css").toExternalForm());
        dialog.getDialogPane().setPrefWidth(680);
    }

    private static Button secondary(String text) {
        Button button = new Button(text); button.getStyleClass().add("secondary-button"); return button;
    }

    private static Button danger(String text) {
        Button button = new Button(text); button.getStyleClass().add("danger-button"); return button;
    }

    private static Label statusLabel(OrganizerModels.EventStatus status) {
        Label label = label(statusText(status), "status-badge");
        label.getStyleClass().add("status-" + status.name().toLowerCase());
        return label;
    }

    private static String statusText(OrganizerModels.EventStatus status) {
        return switch (status) {
            case DRAFT -> "ЧЕРНОВИК";
            case SUBMITTED -> "НА МОДЕРАЦИИ";
            case REJECTED -> "ВОЗВРАЩЕНО";
            case PUBLISHED -> "ОПУБЛИКОВАНО";
            case CANCELLED -> "ОТМЕНЕНО";
            case COMPLETED -> "ЗАВЕРШЕНО";
        };
    }

    private static String registrationWord(long count) {
        long lastTwo = count % 100;
        if (lastTwo >= 11 && lastTwo <= 14) return "регистраций";
        return switch ((int) (count % 10)) {
            case 1 -> "регистрация";
            case 2, 3, 4 -> "регистрации";
            default -> "регистраций";
        };
    }

    private static VBox showLoading(VBox box) {
        box.getChildren().clear();
        ProgressIndicator progress = new ProgressIndicator(); progress.setPrefSize(42, 42);
        VBox loading = new VBox(12, progress, label("Загрузка данных…", "muted-label"));
        loading.setAlignment(Pos.CENTER); loading.setMinHeight(180); box.getChildren().add(loading);
        return loading;
    }

    private static void showError(VBox box, Throwable error) {
        box.getChildren().clear();
        VBox state = emptyState("Не удалось загрузить данные", message(error));
        state.getStyleClass().add("error-state"); box.getChildren().add(state);
    }

    private static VBox emptyState(String title, String description) {
        VBox state = new VBox(9, label(title, "empty-title"), label(description, "muted-label"));
        state.getStyleClass().add("empty-state"); return state;
    }

    private static Label label(String text, String style) {
        Label label = new Label(text); label.getStyleClass().add(style); return label;
    }

    private static String message(Throwable error) {
        return error instanceof ApiException api ? api.getMessage() : "Произошла непредвиденная ошибка.";
    }

    private static void alert(Alert.AlertType type, String title, String text) {
        Dialogs.notice(type, title, text);
    }

    private static boolean confirmed(String header, String text) {
        return Dialogs.confirm("Подтверждение", header, text);
    }

    private static String format(OffsetDateTime value) {
        return value.atZoneSameInstant(ZoneId.systemDefault()).format(DATE_TIME);
    }

    private static String localTime(OffsetDateTime value) {
        return value.atZoneSameInstant(ZoneId.systemDefault()).format(TIME);
    }

    private static LocalDate localDate(OffsetDateTime value) {
        return value.atZoneSameInstant(ZoneId.systemDefault()).toLocalDate();
    }

    private static LocalTime parseTime(String value) throws DateTimeParseException {
        return LocalTime.parse(value.strip(), TIME);
    }

    private static OffsetDateTime atOffset(LocalDate date, LocalTime time) {
        return date.atTime(time).atZone(ZoneId.systemDefault()).toOffsetDateTime();
    }
}
